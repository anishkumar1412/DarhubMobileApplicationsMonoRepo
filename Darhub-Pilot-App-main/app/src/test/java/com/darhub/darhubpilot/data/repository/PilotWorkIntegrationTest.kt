package com.darhub.darhubpilot.data.repository

import com.darhub.darhubpilot.data.auth.*
import com.darhub.darhubpilot.data.mapper.AssignmentMapper
import com.darhub.darhubpilot.data.model.FertilizerInput
import com.darhub.darhubpilot.data.model.OrderType
import com.darhub.darhubpilot.data.model.PilotProfile
import com.darhub.darhubpilot.data.model.RequestState
import com.darhub.darhubpilot.data.network.ApiClient
import com.darhub.darhubpilot.data.network.RetrofitTokenRefresher
import com.google.gson.JsonParser
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Drives the app's work layer (PilotWorkRepository: real Retrofit, real interceptor/authenticator, real Gson models)
 * against a REAL Darhub backend. Skipped unless DARHUB_IT_BASE_URL is set:
 *
 *   DARHUB_IT_BASE_URL=http://localhost:5678/ ./gradlew :app:testDebugUnitTest --tests '*PilotWorkIntegrationTest*'
 *
 * It creates throw-away users, a drone and bookings, so it is meant for a development backend.
 */
class PilotWorkIntegrationTest {

    private val baseUrl: String? = System.getenv("DARHUB_IT_BASE_URL")
    private val plain = OkHttpClient()
    private val json = "application/json".toMediaTypeOrNull()

    // ---- tiny helpers for the parts of the flow that belong to the farmer / admin side ----
    private fun post(path: String, body: String, token: String? = null): com.google.gson.JsonObject {
        val req = Request.Builder().url(baseUrl + path).post(body.toRequestBody(json)).apply { token?.let { header("Authorization", "Bearer $it") } }.build()
        plain.newCall(req).execute().use { return JsonParser.parseString(it.body!!.string()).asJsonObject }
    }

    private fun multipartPost(path: String, fields: Map<String, String>): com.google.gson.JsonObject {
        val b = MultipartBody.Builder().setType(MultipartBody.FORM)
        fields.forEach { (k, v) -> b.addFormDataPart(k, v) }
        plain.newCall(Request.Builder().url(baseUrl + path).post(b.build()).build()).execute().use {
            return JsonParser.parseString(it.body!!.string()).asJsonObject
        }
    }

    private fun istDate(offsetDays: Int): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Kolkata")).apply { add(Calendar.DAY_OF_MONTH, offsetDays) }
        return SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).apply { timeZone = TimeZone.getTimeZone("Asia/Kolkata") }.format(cal.time)
    }

    private class Sink : ProfileStore {
        override fun save(profile: PilotProfile) {}
        override fun clear() {}
    }

    @Test fun `pilot work lifecycle against the real backend`() = runBlocking {
        assumeTrue("set DARHUB_IT_BASE_URL to run", baseUrl != null)
        val n = System.currentTimeMillis().toString().takeLast(8)

        // --- farmer (books), admin side (assigns): done over plain HTTP ---
        val farmerEmail = "pwit.farmer.$n@example.com"
        val farmerReg = multipartPost("api/user/farmer-registration", mapOf(
            "first_name" to "Pwit", "last_name" to "Farmer$n", "email" to farmerEmail, "password" to "Secret@123",
            "mobile_number" to "95$n", "dob" to "1985-05-05", "isverifyEmail" to "true", "isMobileVerify" to "true"))
        val farmerId = farmerReg["user_id"].asInt
        val farmerToken = post("api/login", """{"identifier":"$farmerEmail","password":"Secret@123"}""")["token"].asString

        // --- the pilot, through the app's own auth stack ---
        val storage = InMemoryTokenStorage()
        val manager = TokenManager(storage, RetrofitTokenRefresher(baseUrl!!, ApiClient.createRefreshClient(false)))
        val api = ApiClient.createApiService(baseUrl, ApiClient.createClient(manager, false))
        val form = PilotRegistrationForm("Pwit", "Pilot$n", "pwit.pilot.$n@example.com", "96$n", "Secret@123", null, null, null, emptyMap())
        val auth = AuthRepository(api, manager, Sink()) { f ->
            fun t(v: String) = v.toRequestBody("text/plain; charset=utf-8".toMediaTypeOrNull())
            RegistrationPayload(mapOf("first_name" to t(f.firstName), "last_name" to t(f.lastName), "email" to t(f.email),
                "mobile_number" to t(f.mobile), "password" to t(f.password), "isverifyEmail" to t("true"), "isMobileVerify" to t("false")), emptyList())
        }
        val profile = (auth.registerAndLogin(form) as AuthResult.Success).value
        val droneId = post("admin/drones", """{"model":"T40","name":"PWIT Drone $n","pilot_user_id":${profile.id},"owner_id":${profile.id}}""")["droneId"].asInt

        fun book(startOffset: Int): String {
            val order = post("order/create-order", """{"start_date":"${istDate(startOffset)}","crop_type_id":5,"land_in_acers":6,"user_id":$farmerId,
              "address":{"state":"7","district":"16","block":"83","address1":"PWIT Farm","village":"Hingna","pincode":"440016"}}""", farmerToken)
            return order["booking_id"].asString
        }
        val today = istDate(0); val tomorrow = istDate(1)
        val acceptedBooking = book(0)
        post("order/assign-work/$acceptedBooking", """{"drone_id":$droneId,"working_date":["$today","$tomorrow"]}""")
        val declinedBooking = book(10)
        post("order/assign-work/$declinedBooking", """{"drone_id":$droneId,"working_date":["${istDate(10)}"]}""")

        val work = PilotWorkRepository(api)

        // 1. the new requests arrive, already in the shape the screens use
        assertTrue(work.refresh(0) is AuthResult.Success)
        val requests = work.all().mapNotNull(AssignmentMapper::toRequest)
        assertEquals(2, requests.size)
        assertTrue("both are new requests", requests.all { it.state == RequestState.PENDING })
        val r = requests.first { it.requestId == acceptedBooking }
        assertEquals("Cotton", r.cropName); assertEquals(6.0, r.farmAreaAcres, 0.0); assertTrue(r.fullAddress.contains("Hingna"))
        assertTrue("not accepted yet, so not an order", work.all().mapNotNull(AssignmentMapper::toOrder).isEmpty())

        // 2. decline one with a reason
        val tooShort = work.reject(declinedBooking, "no") as AuthResult.Failure
        assertEquals(AuthErrorKind.Validation, tooShort.error.kind)
        assertTrue(work.reject(declinedBooking, "Wind forecast too strong that week") is AuthResult.Success)
        val declined = work.get(declinedBooking)!!
        assertEquals("DECLINED", declined.requestStatus)
        assertEquals("Wind forecast too strong that week", AssignmentMapper.toRequest(declined)!!.declineReason)

        // 3. accept the other: it becomes an upcoming order, and today can be started
        assertTrue(work.accept(acceptedBooking) is AuthResult.Success)
        var a = work.get(acceptedBooking)!!
        assertEquals("ACCEPTED", a.requestStatus)
        assertEquals(OrderType.UPCOMING, AssignmentMapper.toOrder(a)!!.cardType)
        assertEquals("only today is due", today, AssignmentMapper.startableDay(a)?.date)
        assertNotNull("the farmer's number is shared after accepting", a.farmer.phone)

        // 4. a future day cannot be started: the backend's explanation reaches the app
        val early = work.startDay(acceptedBooking, tomorrow) as AuthResult.Failure
        assertEquals(AuthErrorKind.Conflict, early.error.kind)
        assertTrue(early.error.serverMessage.orEmpty().contains("future"))

        // 5. start today -> the order is ongoing
        assertTrue(work.startDay(acceptedBooking, today) is AuthResult.Success)
        a = work.get(acceptedBooking)!!
        assertEquals(OrderType.ACTIVE, AssignmentMapper.toOrder(a)!!.cardType)
        val running = AssignmentMapper.runningDay(a)!!
        assertEquals(today, running.date)

        // 6. submit the day with chemicals, cash and a photo
        val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0, 16, 74, 70, 73, 70, 0)
        val submit = work.submitDay(acceptedBooking, running.logId, today, 6.0,
            listOf(FertilizerInput("Urea", "50", "Bottle", "1 L")), 600.0, jpeg)
        assertTrue("submit failed: $submit", submit is AuthResult.Success)

        // 7. the saved day reads back as a finished log, chemicals and cash included
        val detail = (work.loadDetail(acceptedBooking) as AuthResult.Success).value
        val finished = detail.days.first { it.date == today }
        assertEquals("completed", finished.dayStatus)
        val log = AssignmentMapper.toDailyLog(finished)
        assertEquals(6.0, log.acresCoveredToday, 0.0)
        assertEquals("Urea", log.fertilizersAdded.single().name)
        assertEquals(600.0, log.cashCollectedToday, 0.0)
        assertNotNull("photo was stored", finished.landImageUrl)
        assertTrue("start and end times were recorded", AssignmentMapper.timelineOf(finished).size == 2)
        assertEquals("day 2 is still ahead, so the mission is upcoming again", OrderType.UPCOMING, AssignmentMapper.toOrder(work.get(acceptedBooking)!!)!!.cardType)

        // 8. another pilot's token cannot see or act on this booking
        val other = Stack(baseUrl, n + "x")
        assertTrue(other.work.refresh(0) is AuthResult.Success)
        assertTrue("the other pilot has no bookings", other.work.all().isEmpty())
        assertEquals(AuthErrorKind.NotFound, (other.work.loadDetail(acceptedBooking) as AuthResult.Failure).error.kind)
        assertEquals(AuthErrorKind.Forbidden, (other.work.startDay(acceptedBooking, today) as AuthResult.Failure).error.kind)
    }

    /** A second, unrelated pilot with its own token. */
    private inner class Stack(baseUrl: String, suffix: String) {
        val work: PilotWorkRepository
        init {
            val storage = InMemoryTokenStorage()
            val manager = TokenManager(storage, RetrofitTokenRefresher(baseUrl, ApiClient.createRefreshClient(false)))
            val api = ApiClient.createApiService(baseUrl, ApiClient.createClient(manager, false))
            val email = "pwit.other.$suffix@example.com"
            val reg = multipartPost("api/user/pilot-registration", mapOf(
                "first_name" to "Other", "last_name" to "Pilot", "email" to email, "password" to "Secret@123",
                "mobile_number" to "97${suffix.take(8)}".take(10).padEnd(10, '0'), "isverifyEmail" to "true", "isMobileVerify" to "true"))
            assertTrue(reg["success"].asBoolean)
            runBlocking { assertTrue(AuthRepository(api, manager, Sink()) { RegistrationPayload(emptyMap(), emptyList()) }.login(email, "Secret@123") is AuthResult.Success) }
            work = PilotWorkRepository(api)
        }
    }
}
