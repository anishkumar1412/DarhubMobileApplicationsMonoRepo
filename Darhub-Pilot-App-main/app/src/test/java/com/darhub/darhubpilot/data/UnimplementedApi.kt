package com.darhub.darhubpilot.data

import com.darhub.darhubpilot.data.model.*
import com.darhub.darhubpilot.data.network.DarhubApiService
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response

/** Base for test fakes of the backend API: every call fails loudly unless a test overrides it. */
open class UnimplementedApi : DarhubApiService {
    private fun nope(): Nothing = throw IllegalStateException("API call not stubbed in this test")

    override suspend fun login(request: LoginRequest): Response<LoginResponse> = nope()
    override suspend fun me(): Response<MeResponse> = nope()
    override suspend fun sendOtp(request: SendOtpRequest): Response<SendOtpResponse> = nope()
    override suspend fun verifyOtp(request: VerifyOtpRequest): Response<ApiMessage> = nope()
    override suspend fun registerPilot(fields: Map<String, RequestBody>, files: List<MultipartBody.Part>): Response<RegisterResponse> = nope()
    override suspend fun getAssignments(): Response<AssignmentsResponse> = nope()
    override suspend fun getAssignment(bookingId: String): Response<AssignmentDetailResponse> = nope()
    override suspend fun acceptAssignment(request: AcceptRequest): Response<WorkActionResponse> = nope()
    override suspend fun rejectAssignment(request: RejectRequest): Response<WorkActionResponse> = nope()
    override suspend fun startDay(request: StartDayRequest): Response<WorkActionResponse> = nope()
    override suspend fun updateWork(request: WorkDayRequest): Response<WorkActionResponse> = nope()
    override suspend fun endDay(request: WorkDayRequest): Response<WorkActionResponse> = nope()
    override suspend fun uploadFieldImage(logId: Int, image: MultipartBody.Part): Response<WorkActionResponse> = nope()
}
