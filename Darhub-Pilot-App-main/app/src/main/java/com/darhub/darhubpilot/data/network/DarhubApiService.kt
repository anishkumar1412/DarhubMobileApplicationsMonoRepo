package com.darhub.darhubpilot.data.network

import com.darhub.darhubpilot.data.model.AcceptRequest
import com.darhub.darhubpilot.data.model.ApiMessage
import com.darhub.darhubpilot.data.model.AssignmentDetailResponse
import com.darhub.darhubpilot.data.model.AssignmentsResponse
import com.darhub.darhubpilot.data.model.LoginRequest
import com.darhub.darhubpilot.data.model.LoginResponse
import com.darhub.darhubpilot.data.model.MeResponse
import com.darhub.darhubpilot.data.model.RegisterResponse
import com.darhub.darhubpilot.data.model.RejectRequest
import com.darhub.darhubpilot.data.model.SendOtpRequest
import com.darhub.darhubpilot.data.model.SendOtpResponse
import com.darhub.darhubpilot.data.model.StartDayRequest
import com.darhub.darhubpilot.data.model.VerifyOtpRequest
import com.darhub.darhubpilot.data.model.WorkActionResponse
import com.darhub.darhubpilot.data.model.WorkDayRequest
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.PartMap
import retrofit2.http.Path

/**
 * The Darhub backend's endpoints used by the Pilot app.
 *
 * Endpoints marked with [NO_AUTH] are public: they are sent without an Authorization header.
 * Every other endpoint automatically gets the access token from [AuthInterceptor].
 * The token refresh endpoint is deliberately not here: it lives on a separate client (see [AuthRefreshApi]).
 */
interface DarhubApiService {

    @Headers(NO_AUTH)
    @POST("api/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    /** The authenticated pilot. Also how the app checks that a stored session is still valid. */
    @GET("api/user/me")
    suspend fun me(): Response<MeResponse>

    @Headers(NO_AUTH)
    @POST("api/otp/send-otp")
    suspend fun sendOtp(@Body request: SendOtpRequest): Response<SendOtpResponse>

    @Headers(NO_AUTH)
    @POST("api/otp/verify-otp")
    suspend fun verifyOtp(@Body request: VerifyOtpRequest): Response<ApiMessage>

    @Headers(NO_AUTH)
    @Multipart
    @POST("api/user/pilot-registration")
    suspend fun registerPilot(
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part files: List<MultipartBody.Part>
    ): Response<RegisterResponse>

    // ── The pilot's assigned bookings and the work on them (all need the login token) ──

    /** Every booking assigned to the logged-in pilot (requests and orders). */
    @GET("api/pilot/work/assignments")
    suspend fun getAssignments(): Response<AssignmentsResponse>

    /** One assigned booking with per-day work details and its timeline. */
    @GET("api/pilot/work/assignments/{booking_id}")
    suspend fun getAssignment(@Path("booking_id") bookingId: String): Response<AssignmentDetailResponse>

    /** Accept the booking (all of the pilot's open days). */
    @POST("api/pilot/work/confirm-assignment")
    suspend fun acceptAssignment(@Body request: AcceptRequest): Response<WorkActionResponse>

    /** Decline the booking; a reason is required. */
    @POST("api/pilot/work/reject-assignment")
    suspend fun rejectAssignment(@Body request: RejectRequest): Response<WorkActionResponse>

    @POST("api/pilot/work/start-day")
    suspend fun startDay(@Body request: StartDayRequest): Response<WorkActionResponse>

    @POST("api/pilot/work/update-work")
    suspend fun updateWork(@Body request: WorkDayRequest): Response<WorkActionResponse>

    @POST("api/pilot/work/end-day")
    suspend fun endDay(@Body request: WorkDayRequest): Response<WorkActionResponse>

    /** Field photo for one working day (multipart part name `land_image`; JPG/PNG up to 5 MB). */
    @Multipart
    @POST("api/pilot/work/upload-field-image/{log_id}")
    suspend fun uploadFieldImage(
        @Path("log_id") logId: Int,
        @Part image: MultipartBody.Part
    ): Response<WorkActionResponse>

    // --- Push notifications (docs/PUSH_NOTIFICATIONS.md) ---

    @retrofit2.http.POST("api/notifications/devices")
    suspend fun registerDevice(@retrofit2.http.Body request: com.darhub.darhubpilot.data.model.RegisterDeviceRequest): retrofit2.Response<com.darhub.darhubpilot.data.model.PushAck>

    @retrofit2.http.POST("api/notifications/devices/unregister")
    suspend fun unregisterDevice(@retrofit2.http.Body request: com.darhub.darhubpilot.data.model.UnregisterDeviceRequest): retrofit2.Response<com.darhub.darhubpilot.data.model.PushAck>

    @retrofit2.http.GET("api/notifications")
    suspend fun getNotifications(
        @retrofit2.http.Query("limit") limit: Int = 20,
        @retrofit2.http.Query("before") before: String? = null,
        @retrofit2.http.Query("unread_only") unreadOnly: Boolean? = null
    ): retrofit2.Response<com.darhub.darhubpilot.data.model.NotificationPageResponse>

    @retrofit2.http.GET("api/notifications/unread-count")
    suspend fun getUnreadNotificationCount(): retrofit2.Response<com.darhub.darhubpilot.data.model.UnreadCountResponse>

    @retrofit2.http.POST("api/notifications/{id}/read")
    suspend fun markNotificationRead(@retrofit2.http.Path("id") id: String): retrofit2.Response<com.darhub.darhubpilot.data.model.PushAck>

    @retrofit2.http.POST("api/notifications/read-all")
    suspend fun markAllNotificationsRead(): retrofit2.Response<com.darhub.darhubpilot.data.model.PushAck>
}
