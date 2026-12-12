package com.darhub.darhubfarmer.data.network

import com.darhub.darhubfarmer.data.network.models.*
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.*

interface ApiService {

    // --- OTP Verification APIs ---

    @POST("api/otp/send-otp")
    suspend fun sendOtp(
        @Body request: Map<String, String>
    ): Response<OtpSendResponse>

    @POST("api/otp/verify-otp")
    suspend fun verifyOtp(
        @Body request: Map<String, String>
    ): Response<OtpVerifyResponse>

    // --- Auth APIs ---

    @POST("api/login")
    suspend fun login(
        @Body request: Map<String, String>
    ): Response<LoginResponse>

    // --- New Token APIs ---

    @GET("api/user/me")
    suspend fun getMe(): Response<MeResponse>

    @POST("api/refresh-token")
    suspend fun refreshToken(
        @Header("Authorization") refreshToken: String
    ): Response<TokenResponse>

    @POST("api/refresh-token")
    fun refreshTokenSync(
        @Header("Authorization") refreshToken: String
    ): retrofit2.Call<TokenResponse>

    // --- Registration APIs ---

    @Multipart
    @POST("api/user/farmer-registration")
    suspend fun registerFarmer(
        @Part("first_name") firstName: RequestBody,
        @Part("last_name") lastName: RequestBody,
        @Part("mobile_number") mobileNumber: RequestBody,
        @Part("email") email: RequestBody?, // optional: a farmer may register with the mobile number alone
        @Part("password") password: RequestBody,
        @Part("dob") dob: RequestBody?,
        @Part("role") role: RequestBody,
        @Part("isverifyEmail") isverifyEmail: RequestBody,
        @Part("isMobileVerify") isMobileVerify: RequestBody,
        @Part("address") address: RequestBody, // JSON String
        @Part profileImage: MultipartBody.Part?
    ): Response<RegistrationResponse>

    @Multipart
    @POST("api/user/pilot-registration")
    suspend fun registerPilot(
        @PartMap fields: Map<String, RequestBody>,
        @Part profileImage: MultipartBody.Part?,
        @Part aadharImage: MultipartBody.Part?,
        @Part panCardImage: MultipartBody.Part?,
        @Part dcgaPilotCert: MultipartBody.Part?,
        @Part dcgaPilotLicense: MultipartBody.Part?,
        @Part medicalCertificate: MultipartBody.Part?,
        @Part insuranceDoc: MultipartBody.Part?,
        @Part passbookImage: MultipartBody.Part?
    ): Response<RegistrationResponse>

    // --- Profile Update/Edit APIs (Token attached automatically by AuthInterceptor) ---

    @Multipart
    @PUT("api/user/farmer-edit")
    suspend fun editFarmer(
        @PartMap fields: Map<String, RequestBody>,
        @Part profileImage: MultipartBody.Part?
    ): Response<ApiResponse<Unit>>

    @Multipart
    @PUT("api/user/pilot-edit")
    suspend fun editPilot(
        @PartMap fields: Map<String, RequestBody>,
        @Part profileImage: MultipartBody.Part?
    ): Response<ApiResponse<Unit>>

    // --- Dynamic Farmer Profile APIs (FARMER_PROFILE_API.md) ---

    @GET("api/farmer/home-summary")
    suspend fun getHomeSummary(): Response<HomeSummaryResponse>

    @GET("api/farmer/profile?tab=main")
    suspend fun getMainProfile(): Response<ProfileResponse<MainProfileData>>

    @GET("api/farmer/profile?tab=personal")
    suspend fun getPersonalProfile(): Response<ProfileResponse<PersonalProfileData>>

    @GET("api/farmer/profile?tab=farm")
    suspend fun getFarmProfile(): Response<ProfileResponse<FarmProfileData>>

    @GET("api/farmer/profile?tab=address")
    suspend fun getAddressProfile(): Response<ProfileResponse<AddressListData>>

    @GET("api/farmer/profile?tab=bank")
    suspend fun getBankProfile(): Response<ProfileResponse<BankProfileData>>

    @GET("api/farmer/profile")
    suspend fun getProfileData(
        @Query("tab") tab: String
    ): Response<Any>

    // --- Profile management (token attached automatically by AuthInterceptor) ---

    @POST("api/farmer/addresses")
    suspend fun addFarmerAddress(@Body request: AddressRequest): Response<MutationResponse>

    @PATCH("api/farmer/addresses/{id}")
    suspend fun updateFarmerAddress(@Path("id") id: Int, @Body request: AddressRequest): Response<MutationResponse>

    @DELETE("api/farmer/addresses/{id}")
    suspend fun deleteFarmerAddress(@Path("id") id: Int): Response<MutationResponse>

    @POST("api/farmer/bank-accounts")
    suspend fun addBankAccount(@Body request: BankAccountRequest): Response<MutationResponse>

    @PATCH("api/farmer/bank-accounts/{id}")
    suspend fun updateBankAccount(@Path("id") id: Int, @Body request: BankAccountRequest): Response<MutationResponse>

    @DELETE("api/farmer/bank-accounts/{id}")
    suspend fun deleteBankAccount(@Path("id") id: Int): Response<MutationResponse>

    @POST("api/farmer/upi")
    suspend fun addUpi(@Body request: UpiRequest): Response<MutationResponse>

    @PATCH("api/farmer/upi/{id}")
    suspend fun updateUpi(@Path("id") id: Int, @Body request: UpiRequest): Response<MutationResponse>

    @DELETE("api/farmer/upi/{id}")
    suspend fun deleteUpi(@Path("id") id: Int): Response<MutationResponse>

    @PATCH("api/farmer/profile?tab=personal")
    suspend fun updatePersonalProfile(
        @Body request: UpdatePersonalProfileRequest
    ): Response<ApiResponse<Unit>>

    // --- Farmer Bookings APIs (FARMER_BOOKINGS_API.md) ---

    @GET("api/farmer/bookings/statuses")
    suspend fun getBookingStatuses(): Response<BookingStatusesResponse>

    /** Tiny change detector polled by the Orders screen; the full list is only fetched when `version` changes. */
    @GET("api/farmer/bookings/sync-version")
    suspend fun getBookingsSyncVersion(): Response<BookingSyncVersionResponse>

    @GET("api/farmer/bookings")
    suspend fun getFarmerBookings(
        @Query("status") status: String? = null,
        @Query("page") page: Int? = 1,
        @Query("limit") limit: Int? = 10
    ): Response<FarmerBookingsListResponse>

    @GET("api/farmer/bookings/{booking_id}")
    suspend fun getFarmerBookingDetail(
        @Path("booking_id") bookingId: String
    ): Response<FarmerBookingDetailResponse>

    @POST("api/farmer/bookings/{booking_id}/cancel")
    suspend fun cancelFarmerBooking(
        @Path("booking_id") bookingId: String,
        @Body request: CancelBookingRequest,
        @Header(IDEMPOTENCY_HEADER) idempotencyKey: String
    ): Response<ApiResponse<Unit>>

    @PATCH("api/farmer/bookings/{booking_id}/reschedule")
    suspend fun rescheduleFarmerBooking(
        @Path("booking_id") bookingId: String,
        @Body request: RescheduleBookingRequest
    ): Response<ApiResponse<Unit>>

    @PATCH("api/farmer/bookings/{booking_id}/rate")
    suspend fun rateFarmerBooking(
        @Path("booking_id") bookingId: String,
        @Body request: RateBookingRequest
    ): Response<ApiResponse<Unit>>

    // --- Booking & Location APIs ---

    @GET("api/locations/states")
    suspend fun getStates(): Response<List<StateModel>>

    @GET("api/locations/districts/{state_id}")
    suspend fun getDistricts(
        @Path("state_id") stateId: Int
    ): Response<List<DistrictModel>>

    @GET("api/locations/blocks/{district_id}")
    suspend fun getBlocks(
        @Path("district_id") districtId: Int
    ): Response<List<BlockModel>>

    @GET("api/locations/panchayats/{block_id}")
    suspend fun getPanchayats(
        @Path("block_id") blockId: Int
    ): Response<List<PanchayatModel>>

    /** "Use my current location": the place names the phone's geocoder found -> our state / district / block / panchayat ids. */
    @GET("api/locations/match")
    suspend fun matchLocation(
        @Query("state") state: String?,
        @Query("district") district: String?,
        @Query("places") places: String?
    ): Response<MatchedLocation>

    @GET("order/crops/list")
    suspend fun getCrops(): Response<CropListResponse>

    @POST("order/drone-availability")
    suspend fun checkDroneAvailability(
        @Body request: DroneAvailabilityRequest
    ): Response<DroneAvailabilityResponse>

    @POST("order/quote")
    suspend fun quoteOrder(@Body request: QuoteRequest): Response<QuoteResponse>

    @POST("order/create-order")
    suspend fun createOrder(
        @Body request: CreateOrderRequest,
        @Header(IDEMPOTENCY_HEADER) idempotencyKey: String
    ): Response<CreateOrderResponse>

    @POST("order/verify-otp")
    suspend fun verifyOrderOtp(
        @Body request: VerifyOrderOtpRequest
    ): Response<VerifyOrderOtpResponse>

    @POST("order/filterOrder")
    suspend fun filterOrders(
        @Body request: FilterOrderRequest
    ): Response<FilterOrderResponse>

    // --- Push notifications (docs/PUSH_NOTIFICATIONS.md) ---

    @retrofit2.http.POST("api/notifications/devices")
    suspend fun registerDevice(@retrofit2.http.Body request: com.darhub.darhubfarmer.data.network.models.RegisterDeviceRequest): retrofit2.Response<com.darhub.darhubfarmer.data.network.models.PushAck>

    @retrofit2.http.POST("api/notifications/devices/unregister")
    suspend fun unregisterDevice(@retrofit2.http.Body request: com.darhub.darhubfarmer.data.network.models.UnregisterDeviceRequest): retrofit2.Response<com.darhub.darhubfarmer.data.network.models.PushAck>

    @retrofit2.http.GET("api/notifications")
    suspend fun getNotifications(
        @retrofit2.http.Query("limit") limit: Int = 20,
        @retrofit2.http.Query("before") before: String? = null,
        @retrofit2.http.Query("unread_only") unreadOnly: Boolean? = null
    ): retrofit2.Response<com.darhub.darhubfarmer.data.network.models.NotificationPageResponse>

    @retrofit2.http.GET("api/notifications/unread-count")
    suspend fun getUnreadNotificationCount(): retrofit2.Response<com.darhub.darhubfarmer.data.network.models.UnreadCountResponse>

    @retrofit2.http.POST("api/notifications/{id}/read")
    suspend fun markNotificationRead(@retrofit2.http.Path("id") id: String): retrofit2.Response<com.darhub.darhubfarmer.data.network.models.PushAck>

    @retrofit2.http.POST("api/notifications/read-all")
    suspend fun markAllNotificationsRead(): retrofit2.Response<com.darhub.darhubfarmer.data.network.models.PushAck>
}
