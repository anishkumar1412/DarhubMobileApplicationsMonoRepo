package com.darhub.krishikart.data.network

import com.darhub.krishikart.data.model.ProductDetail
import com.darhub.krishikart.data.network.models.*
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.*

interface ApiService {

    companion object {
        const val BASE_URL = "http://139.59.28.202:5000/"
    }

    // =========================================================================
    // --- Alakab's Authentication & Profile APIs (/api/auth) ---
    // =========================================================================

    // 1. User Signup / Registration (POST /api/auth/signup or /api/auth/register)
    @POST("api/auth/signup")
    suspend fun signup(
        @Body request: SignupRequest
    ): Response<LoginResponse>

    @POST("api/auth/register")
    suspend fun registerAlt(
        @Body request: SignupRequest
    ): Response<LoginResponse>

    // 2. User Login (POST /api/auth/login)
    @POST("api/auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): Response<LoginResponse>

    // 3. Renew Access Token (POST /api/auth/refresh-token)
    @POST("api/auth/refresh-token")
    suspend fun refreshToken(
        @Body request: RefreshTokenRequest
    ): Response<RefreshTokenResponse>

    // 4. Get My Profile & Address (GET /api/auth/me)
    @GET("api/auth/me")
    suspend fun getMyProfile(
        @Header("Authorization") token: String
    ): Response<GetUserProfileResponse>

    // 5. Update Personal Profile (PUT /api/auth/update-profile)
    @PUT("api/auth/update-profile")
    suspend fun updateProfile(
        @Header("Authorization") token: String,
        @Body request: UpdateProfileRequest
    ): Response<UpdateProfileResponse>

    // 6. Update Address Details (PUT /api/auth/update-address)
    @PUT("api/auth/update-address")
    suspend fun updateAddress(
        @Header("Authorization") token: String,
        @Body request: UpdateAuthAddressRequest
    ): Response<UpdateAuthAddressResponse>

    // 7. Send OTP (POST /api/auth/send-otp)
    @POST("api/auth/send-otp")
    suspend fun sendOtp(
        @Body request: OtpSendRequest
    ): Response<OtpSendResponse>

    // 8. Verify OTP (POST /api/auth/verify-otp)
    @POST("api/auth/verify-otp")
    suspend fun verifyOtp(
        @Body request: OtpVerifyRequest
    ): Response<OtpVerifyResponse>

    // 9. Logout (POST /api/auth/logout)
    @POST("api/auth/logout")
    suspend fun logout(
        @Header("Authorization") token: String
    ): Response<ApiResponse<Unit>>

    // --- Location Master Data Endpoints ---
    @GET("api/locations/states")
    suspend fun getStates(): Response<List<StateItem>>

    @GET("api/locations/districts/{state_id}")
    suspend fun getDistricts(
        @Path("state_id") stateId: Int
    ): Response<List<DistrictItem>>

    @GET("api/locations/blocks/{district_id}")
    suspend fun getBlocks(
        @Path("district_id") districtId: Int
    ): Response<List<BlockItem>>

    @GET("api/locations/panchayats/{block_id}")
    suspend fun getPanchayats(
        @Path("block_id") blockId: Int
    ): Response<List<PanchayatItem>>

    // --- Legacy / Multipart Registration Support ---
    @Multipart
    @POST("api/user/farmer-registration")
    suspend fun registerFarmer(
        @Header("Authorization") token: String? = null,
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part profileImage: MultipartBody.Part? = null
    ): Response<RegistrationResponse>

    @POST("api/v1/auth/register")
    suspend fun registerUserJson(
        @Body request: JsonRegistrationRequest
    ): Response<RegistrationResponse>

    @POST("api/v1/auth/login")
    suspend fun loginV1(
        @Body request: LoginRequest
    ): Response<LoginResponse>

    // =========================================================================
    // --- Product Endpoints ---
    // =========================================================================
    @GET("api/products/get-products")
    suspend fun getAllProducts(): Response<GetAllProductsResponse>

    @GET("api/products/get-product/{id}")
    suspend fun getProductById(
        @Path("id") id: String
    ): Response<GetSingleProductResponse>

    @POST("api/products/filter-products")
    suspend fun filterProducts(
        @Body request: FilterProductsRequest
    ): Response<FilterProductsResponse>

    @GET("api/inventory/product/{product_id}")
    suspend fun getProductInventory(
        @Path("product_id") productId: String
    ): Response<GetProductInventoryResponse>

    @GET("api/products")
    suspend fun getProducts(): Response<List<ProductDetail>>

    @GET("api/products/{id}")
    suspend fun getProductDetail(
        @Path("id") id: String
    ): Response<ProductDetail>

    @POST("api/products")
    suspend fun createProduct(
        @Body productDetail: ProductDetail
    ): Response<ApiResponse<Unit>>

    @GET("profile")
    suspend fun getProfileData(
        @Header("Authorization") token: String,
        @Query("tab") tab: String
    ): Response<Any>

    @PUT("profile")
    suspend fun updatePersonalProfile(
        @Header("Authorization") token: String,
        @Query("tab") tab: String,
        @Body request: UpdatePersonalProfileRequest
    ): Response<ApiResponse<Unit>>

    // =========================================================================
    // --- Order Endpoints ---
    // =========================================================================
    @POST("api/orders/create")
    suspend fun createOrder(
        @Header("Authorization") token: String,
        @Body request: CreateOrderRequest
    ): Response<CreateOrderResponse>

    @GET("api/orders/my-orders")
    suspend fun getMyOrders(
        @Header("Authorization") token: String
    ): Response<GetMyOrdersResponse>

    @POST("api/orders/cancel/{order_id}")
    suspend fun cancelOrder(
        @Header("Authorization") token: String,
        @Path("order_id") orderId: String,
        @Body request: CancelOrderRequest
    ): Response<CancelOrderResponse>

    // --- Razorpay payments (the login token is added by RetrofitClient) ---
    @POST("api/payments/create-order")
    suspend fun createPaymentOrder(
        @Body request: CreatePaymentOrderRequest
    ): Response<PaymentResponse<PaymentOrderData>>

    @POST("api/payments/verify")
    suspend fun verifyPayment(
        @Body request: VerifyPaymentRequest
    ): Response<PaymentResponse<PaymentStatusData>>

    @GET("api/payments/status/{order_id}")
    suspend fun getPaymentStatus(
        @Path("order_id") orderId: String
    ): Response<PaymentResponse<PaymentStatusData>>

    // --- Order & Item-Level Live Tracking Endpoints ---
    @GET("api/orders/tracking/{order_id}")
    suspend fun trackFullOrder(
        @Header("Authorization") token: String,
        @Path("order_id") orderId: String
    ): Response<ApiOrderTrackingResponse>

    @GET("api/orders/tracking/{order_id}/item/{order_item_id}")
    suspend fun trackSpecificOrderItem(
        @Header("Authorization") token: String,
        @Path("order_id") orderId: String,
        @Path("order_item_id") orderItemId: Int
    ): Response<ApiSpecificItemTrackingResponse>

    @GET("api/orders/track/{order_id}")
    suspend fun trackAlternativeOrder(
        @Header("Authorization") token: String,
        @Path("order_id") orderId: String
    ): Response<ApiOrderTrackingResponse>

    // =========================================================================
    // --- Alakab's User Profile Backend APIs (15 Endpoints) ---
    // =========================================================================

    // 1. Combined Profile API (GET full profile)
    @GET("api/user-profile/{user_id}")
    suspend fun getCombinedProfile(
        @Path("user_id") userId: String
    ): Response<ApiBaseResponse<CombinedProfileData>>

    // 2. Personal Detail APIs - Create (POST)
    @POST("api/user-profile/personal")
    suspend fun createPersonalDetail(
        @Body request: CreatePersonalDetailRequest
    ): Response<ApiBaseResponse<ApiPersonalDetail>>

    // 3. Personal Detail APIs - Get (GET)
    @GET("api/user-profile/personal/{user_id}")
    suspend fun getPersonalDetail(
        @Path("user_id") userId: String
    ): Response<ApiBaseResponse<ApiPersonalDetail>>

    // 4. Personal Detail APIs - Update (PUT)
    @PUT("api/user-profile/personal/{user_id}")
    suspend fun updatePersonalDetail(
        @Path("user_id") userId: String,
        @Body request: UpdatePersonalDetailRequestPayload
    ): Response<ApiBaseResponse<ApiPersonalDetail>>

    // 5. Personal Detail APIs - Delete (DELETE soft delete)
    @DELETE("api/user-profile/personal/{user_id}")
    suspend fun deletePersonalDetail(
        @Path("user_id") userId: String
    ): Response<ApiBaseResponse<Unit>>

    // 6. Address Detail APIs - Create (POST)
    @POST("api/user-profile/address-detail")
    suspend fun createAddressDetail(
        @Body request: CreateAddressDetailRequest
    ): Response<ApiBaseResponse<ApiAddressDetail>>

    // 7. Address Detail APIs - Get (GET)
    @GET("api/user-profile/address-detail/{user_id}")
    suspend fun getAddressDetail(
        @Path("user_id") userId: String
    ): Response<ApiBaseResponse<ApiAddressDetail>>

    // 8. Address Detail APIs - Update (PUT)
    @PUT("api/user-profile/address-detail/{user_id}")
    suspend fun updateAddressDetail(
        @Path("user_id") userId: String,
        @Body request: UpdateAddressDetailRequestPayload
    ): Response<ApiBaseResponse<ApiAddressDetail>>

    // 9. Address Detail APIs - Delete (DELETE soft delete)
    @DELETE("api/user-profile/address-detail/{user_id}")
    suspend fun deleteAddressDetail(
        @Path("user_id") userId: String
    ): Response<ApiBaseResponse<Unit>>

    // 10. Saved Delivery Address APIs - Add new (POST)
    @POST("api/user-profile/addresses")
    suspend fun addSavedAddress(
        @Body request: CreateSavedAddressRequest
    ): Response<ApiBaseResponse<ApiSavedAddress>>

    // 11. Saved Delivery Address APIs - Get all (GET)
    @GET("api/user-profile/addresses/{user_id}")
    suspend fun getSavedAddresses(
        @Path("user_id") userId: String
    ): Response<ApiBaseResponse<List<ApiSavedAddress>>>

    // 12. Saved Delivery Address APIs - Get single by ID (GET)
    @GET("api/user-profile/addresses/detail/{id}")
    suspend fun getSavedAddressById(
        @Path("id") id: String
    ): Response<ApiBaseResponse<ApiSavedAddress>>

    // 13. Saved Delivery Address APIs - Update (PUT)
    @PUT("api/user-profile/addresses/{id}")
    suspend fun updateSavedAddress(
        @Path("id") id: String,
        @Body request: UpdateSavedAddressRequestPayload
    ): Response<ApiBaseResponse<ApiSavedAddress>>

    // 14. Saved Delivery Address APIs - Delete (DELETE soft delete)
    @DELETE("api/user-profile/addresses/{id}")
    suspend fun deleteSavedAddress(
        @Path("id") id: String
    ): Response<ApiBaseResponse<Unit>>

    // 15. Saved Delivery Address APIs - Set as Default (PATCH)
    @PATCH("api/user-profile/addresses/{id}/set-default")
    suspend fun setAddressAsDefault(
        @Path("id") id: String
    ): Response<ApiBaseResponse<ApiSavedAddress>>

    // =========================================================================
    // --- Category Endpoints ---
    // =========================================================================
    @GET("api/categories")
    suspend fun getCategories(): Response<CategoryResponse>

    // =========================================================================
    // --- Crop & Disease Care Endpoints ---
    // =========================================================================
    @GET("api/crops")
    suspend fun getCrops(
        @Query("search") search: String? = null
    ): Response<CropsResponse>

    @GET("api/crops/{crop_id}/diseases")
    suspend fun getCropDiseases(
        @Path("crop_id") cropId: Int
    ): Response<CropDiseasesResponse>

    @GET("api/crops/{crop_id}/diseases/{disease_id}")
    suspend fun getDiseaseDetails(
        @Path("crop_id") cropId: Int,
        @Path("disease_id") diseaseId: Int
    ): Response<DiseaseDetailResponse>

    @GET("api/crop-diseases/{crop_disease_id}")
    suspend fun getDiseaseDetailsByCropDiseaseId(
        @Path("crop_disease_id") cropDiseaseId: Int
    ): Response<DiseaseDetailResponse>
}
