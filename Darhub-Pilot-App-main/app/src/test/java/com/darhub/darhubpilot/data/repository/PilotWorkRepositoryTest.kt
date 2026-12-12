package com.darhub.darhubpilot.data.repository

import com.darhub.darhubpilot.data.UnimplementedApi
import com.darhub.darhubpilot.data.auth.AuthErrorKind
import com.darhub.darhubpilot.data.auth.AuthResult
import com.darhub.darhubpilot.data.model.*
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Response
import java.io.IOException

class PilotWorkRepositoryTest {

    private fun a(id: String, request: String = "PENDING") = Assignment(bookingId = id, requestStatus = request)
    private fun ok() = Response.success(WorkActionResponse(true, "ok"))
    private fun err(code: Int, json: String) = Response.error<WorkActionResponse>(code, json.toResponseBody("application/json".toMediaType()))

    private class FakeApi : UnimplementedApi() {
        var list: List<Assignment> = emptyList()
        var listCalls = 0
        val calls = mutableListOf<String>()
        var failOn: String? = null
        var failResponse: () -> Response<WorkActionResponse> = { throw IOException("offline") }
        var lastWork: WorkDayRequest? = null
        var lastReject: RejectRequest? = null
        var lastPartName: String? = null

        private fun step(name: String): Response<WorkActionResponse> {
            calls += name
            return if (failOn == name) failResponse() else Response.success(WorkActionResponse(true, "ok"))
        }

        override suspend fun getAssignments(): Response<AssignmentsResponse> { listCalls++; return Response.success(AssignmentsResponse(true, list.size, list)) }
        override suspend fun getAssignment(bookingId: String) = Response.success(AssignmentDetailResponse(true, list.firstOrNull { it.bookingId == bookingId }?.copy(cropName = "detailed")))
        override suspend fun acceptAssignment(request: AcceptRequest) = step("accept")
        override suspend fun rejectAssignment(request: RejectRequest): Response<WorkActionResponse> { lastReject = request; return step("reject") }
        override suspend fun startDay(request: StartDayRequest) = step("start")
        override suspend fun updateWork(request: WorkDayRequest): Response<WorkActionResponse> { lastWork = request; return step("update") }
        override suspend fun endDay(request: WorkDayRequest) = step("end")
        override suspend fun uploadFieldImage(logId: Int, image: MultipartBody.Part): Response<WorkActionResponse> {
            lastPartName = image.headers?.get("Content-Disposition"); return step("upload:$logId")
        }
    }

    @Test fun `refresh loads the list and exposes it`() = runBlocking {
        val api = FakeApi().apply { list = listOf(a("b1"), a("b2")) }
        val repo = PilotWorkRepository(api)
        assertTrue(repo.all().isEmpty())

        assertTrue(repo.refresh() is AuthResult.Success)
        assertEquals(listOf("b1", "b2"), repo.all().map { it.bookingId })
        assertEquals("b2", repo.get("b2")?.bookingId)
        assertNull(repo.get("missing"))
    }

    @Test fun `screens loading at the same moment share one server call`() = runBlocking {
        val api = FakeApi().apply { list = listOf(a("b1")) }
        val repo = PilotWorkRepository(api)
        repo.refresh(); repo.refresh(); repo.refresh()
        assertEquals(1, api.listCalls)

        repo.refresh(maxAgeMillis = 0)           // forced
        assertEquals(2, api.listCalls)
    }

    @Test fun `accept sends the request then reloads the list from the server`() = runBlocking {
        val api = FakeApi().apply { list = listOf(a("b1", "ACCEPTED")) }
        val repo = PilotWorkRepository(api)
        repo.refresh()
        val before = api.listCalls

        assertTrue(repo.accept("b1") is AuthResult.Success)
        assertEquals(listOf("accept"), api.calls)
        assertEquals("a reload follows the action", before + 1, api.listCalls)
    }

    @Test fun `reject sends the reason trimmed`() = runBlocking {
        val api = FakeApi()
        val repo = PilotWorkRepository(api)
        assertTrue(repo.reject("b1", "  Drone under maintenance  ") is AuthResult.Success)
        assertEquals("Drone under maintenance", api.lastReject?.reason)
        assertEquals("b1", api.lastReject?.bookingId)
    }

    @Test fun `a refused action reports the backend message and does not reload`() = runBlocking {
        val api = FakeApi().apply {
            failOn = "start"
            failResponse = { err(409, """{"success":false,"message":"2026-10-05 is in the future."}""") }
        }
        val repo = PilotWorkRepository(api)

        val result = repo.startDay("b1", "2026-10-05") as AuthResult.Failure

        assertEquals(AuthErrorKind.Conflict, result.error.kind)
        assertEquals("2026-10-05 is in the future.", result.error.serverMessage)
        assertEquals(0, api.listCalls)
    }

    @Test fun `an action while the server cannot be reached is a ServerUnreachable error`() = runBlocking {
        val api = FakeApi().apply { failOn = "accept" }
        assertEquals(AuthErrorKind.ServerUnreachable, ((PilotWorkRepository(api).accept("b1")) as AuthResult.Failure).error.kind)
    }

    @Test fun `submit saves the work, uploads the photo, then ends the day, in that order`() = runBlocking {
        val api = FakeApi()
        val repo = PilotWorkRepository(api)

        val result = repo.submitDay("b1", logId = 42, date = "2026-10-04", acresCovered = 5.0,
            chemicals = listOf(FertilizerInput("Urea", "50", "Bottle", "1 L")), cashCollected = 600.0, fieldPhotoJpeg = byteArrayOf(1, 2, 3))

        assertTrue(result is AuthResult.Success)
        assertEquals(listOf("update", "upload:42", "end"), api.calls)
        assertEquals(5.0, api.lastWork?.completedAcres)
        assertEquals("Urea 50 Bottle (1 L)", api.lastWork?.fertilizerUsed)
        assertEquals("Cash collected: ₹600", api.lastWork?.notes)
        assertTrue(api.lastPartName.orEmpty().contains("land_image"))
    }

    @Test fun `without a photo no upload is attempted`() = runBlocking {
        val api = FakeApi()
        PilotWorkRepository(api).submitDay("b1", 1, "2026-10-04", 3.0, emptyList(), 0.0, null)
        assertEquals(listOf("update", "end"), api.calls)
        assertNull(api.lastWork?.fertilizerUsed)
        assertNull(api.lastWork?.notes)
    }

    @Test fun `if saving the work fails the day is NOT ended`() = runBlocking {
        val api = FakeApi().apply { failOn = "update" }
        val result = PilotWorkRepository(api).submitDay("b1", 1, "2026-10-04", 3.0, emptyList(), 0.0, byteArrayOf(1))
        assertTrue(result is AuthResult.Failure)
        assertEquals(listOf("update"), api.calls)
    }

    @Test fun `if the photo upload fails the day is NOT ended, so the pilot can retry`() = runBlocking {
        val api = FakeApi().apply { failOn = "upload:1" }
        val result = PilotWorkRepository(api).submitDay("b1", 1, "2026-10-04", 3.0, emptyList(), 0.0, byteArrayOf(1))
        assertTrue(result is AuthResult.Failure)
        assertEquals(listOf("update", "upload:1"), api.calls)
    }

    @Test fun `loadDetail stores the detailed copy`() = runBlocking {
        val api = FakeApi().apply { list = listOf(a("b1")) }
        val repo = PilotWorkRepository(api)
        repo.refresh()
        assertNull(repo.get("b1")?.cropName)

        repo.loadDetail("b1")
        assertEquals("detailed", repo.get("b1")?.cropName)
    }

    @Test fun `clear forgets every booking`() = runBlocking {
        val api = FakeApi().apply { list = listOf(a("b1")) }
        val repo = PilotWorkRepository(api)
        repo.refresh(); repo.loadDetail("b1")

        repo.clear()

        assertTrue(repo.all().isEmpty())
        assertNull(repo.get("b1"))
        repo.refresh()                           // not treated as fresh after a clear
        assertEquals(2, api.listCalls)
    }
}
