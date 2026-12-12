package com.darhub.darhubpilot.data.repository

import com.darhub.darhubpilot.data.auth.AuthError
import com.darhub.darhubpilot.data.auth.AuthErrorKind
import com.darhub.darhubpilot.data.auth.AuthOperation
import com.darhub.darhubpilot.data.auth.AuthResult
import com.darhub.darhubpilot.data.auth.safeApiCall
import com.darhub.darhubpilot.data.mapper.CashNote
import com.darhub.darhubpilot.data.mapper.ChemicalFormat
import com.darhub.darhubpilot.data.model.AcceptRequest
import com.darhub.darhubpilot.data.model.Assignment
import com.darhub.darhubpilot.data.model.FertilizerInput
import com.darhub.darhubpilot.data.model.RejectRequest
import com.darhub.darhubpilot.data.model.StartDayRequest
import com.darhub.darhubpilot.data.model.WorkDayRequest
import com.darhub.darhubpilot.data.network.ApiClient
import com.darhub.darhubpilot.data.network.DarhubApiService
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.ConcurrentHashMap

/**
 * The pilot's bookings: loads them from the backend, keeps the latest copy in memory for the screens, and performs
 * the actions on them (accept, decline with a reason, start a day, submit a day).
 *
 * After every successful action the data is reloaded from the server, so what the screens show is always what the
 * backend holds, never a local guess.
 */
class PilotWorkRepository(private val api: DarhubApiService) {

    @Volatile private var assignments: List<Assignment> = emptyList()
    @Volatile private var lastRefreshAt = 0L
    private val details = ConcurrentHashMap<String, Assignment>()
    private val refreshLock = Mutex()

    /** The last list loaded from the server (empty until the first [refresh]). */
    fun all(): List<Assignment> = assignments

    /** One booking: the detailed copy if it was loaded, else the list copy. */
    fun get(bookingId: String): Assignment? = details[bookingId] ?: assignments.firstOrNull { it.bookingId == bookingId }

    /**
     * Reloads every assigned booking. Several screens ask at once (each tab of the orders screen, for example), so
     * callers queue up and a load that finished less than [maxAgeMillis] ago is reused instead of asking the server
     * again. Pass 0 to force a reload (done after every action).
     */
    suspend fun refresh(maxAgeMillis: Long = DEFAULT_MAX_AGE_MILLIS): AuthResult<List<Assignment>> = refreshLock.withLock {
        if (maxAgeMillis > 0 && System.currentTimeMillis() - lastRefreshAt < maxAgeMillis) {
            return@withLock AuthResult.Success(assignments)
        }
        when (val result = safeApiCall(AuthOperation.Work) { api.getAssignments() }) {
            is AuthResult.Success -> {
                assignments = result.value.assignments
                lastRefreshAt = System.currentTimeMillis()
                details.keys.retainAll(assignments.map { it.bookingId }.toSet())
                AuthResult.Success(assignments)
            }
            is AuthResult.Failure -> result
        }
    }

    /** Loads one booking with per-day work details and its timeline. */
    suspend fun loadDetail(bookingId: String): AuthResult<Assignment> =
        when (val result = safeApiCall(AuthOperation.Work) { api.getAssignment(bookingId) }) {
            is AuthResult.Success -> result.value.assignment
                ?.also { details[bookingId] = it }
                ?.let { AuthResult.Success(it) }
                ?: AuthResult.Failure(AuthError(AuthErrorKind.NotFound))
            is AuthResult.Failure -> result
        }

    /** Accepts the booking (all open days). */
    suspend fun accept(bookingId: String): AuthResult<Unit> =
        action { api.acceptAssignment(AcceptRequest(bookingId)) }

    /** Declines the booking. The backend requires a reason of at least 3 characters. */
    suspend fun reject(bookingId: String, reason: String): AuthResult<Unit> =
        action { api.rejectAssignment(RejectRequest(bookingId, reason.trim())) }

    /** Starts the working day [date] (YYYY-MM-DD). */
    suspend fun startDay(bookingId: String, date: String): AuthResult<Unit> =
        action { api.startDay(StartDayRequest(bookingId, date)) }

    /**
     * Submits a finished day in the order the backend needs: save the work details, upload the field photo
     * (if any), then end the day. Each step is safe to repeat, so after a failure the pilot can simply submit again.
     */
    suspend fun submitDay(
        bookingId: String,
        logId: Int,
        date: String,
        acresCovered: Double,
        chemicals: List<FertilizerInput>,
        cashCollected: Double,
        fieldPhotoJpeg: ByteArray?
    ): AuthResult<Unit> {
        val work = WorkDayRequest(
            bookingId = bookingId,
            workingDate = date,
            completedAcres = acresCovered,
            fertilizerUsed = ChemicalFormat.encode(chemicals),
            notes = CashNote.encode(cashCollected),
            cashCollected = cashCollected.takeIf { it > 0 }   // a real field the server validates and adds to the order's cash total
        )

        when (val r = safeApiCall(AuthOperation.Work) { api.updateWork(work) }) {
            is AuthResult.Failure -> return r
            is AuthResult.Success -> Unit
        }

        if (fieldPhotoJpeg != null) {
            val part = MultipartBody.Part.createFormData(
                "land_image", "field_$date.jpg", fieldPhotoJpeg.toRequestBody("image/jpeg".toMediaTypeOrNull())
            )
            when (val r = safeApiCall(AuthOperation.Work) { api.uploadFieldImage(logId, part) }) {
                is AuthResult.Failure -> return r
                is AuthResult.Success -> Unit
            }
        }

        return action { api.endDay(work) }
    }

    /** Forgets everything (logout / session end): the next pilot must never see this pilot's bookings. */
    fun clear() {
        assignments = emptyList()
        lastRefreshAt = 0L
        details.clear()
    }

    private suspend fun action(call: suspend () -> retrofit2.Response<com.darhub.darhubpilot.data.model.WorkActionResponse>): AuthResult<Unit> =
        when (val r = safeApiCall(AuthOperation.Work, call)) {
            is AuthResult.Failure -> r
            is AuthResult.Success -> {
                refresh(maxAgeMillis = 0) // pick up the new state from the server; a failed reload does not undo a successful action
                AuthResult.Success(Unit)
            }
        }
}

private const val DEFAULT_MAX_AGE_MILLIS = 4_000L

/** Process-wide instance used by the screens. */
object PilotWork {
    val repository: PilotWorkRepository by lazy { PilotWorkRepository(ApiClient.apiService) }

    fun clear() {
        repository.clear()
    }
}
