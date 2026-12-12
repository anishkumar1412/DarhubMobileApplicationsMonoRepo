package com.darhub.krishikart.data.repository

import com.darhub.krishikart.data.network.RetrofitClient
import com.darhub.krishikart.data.network.models.*
import okhttp3.MediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response

class UserRepository {

    private val api = RetrofitClient.instance

    // =========================================================================
    // --- Alakab's Authentication & Profile APIs ---
    // =========================================================================

    suspend fun signup(request: SignupRequest): Response<LoginResponse> {
        return try {
            val response = api.signup(request)
            if (response.isSuccessful || response.code() == 409 || response.code() == 400) {
                response
            } else {
                api.registerAlt(request)
            }
        } catch (e: Exception) {
            api.registerAlt(request)
        }
    }

    suspend fun login(identifier: String, password: String): Response<LoginResponse> {
        val request = LoginRequest(
            identifier = identifier,
            password = password,
            deviceType = "android"
        )
        return try {
            val response = api.login(request)
            if (response.isSuccessful || response.code() == 401 || response.code() == 403) {
                response
            } else {
                api.loginV1(request)
            }
        } catch (e: Exception) {
            api.loginV1(request)
        }
    }

    suspend fun sendOtp(mobileNumber: String?, email: String? = null): Response<OtpSendResponse> {
        val request = OtpSendRequest(
            mobileNumber = mobileNumber?.takeIf { it.isNotBlank() },
            email = email?.takeIf { it.isNotBlank() }
        )
        return api.sendOtp(request)
    }

    suspend fun verifyOtp(
        mobileOtp: String?,
        emailOtp: String?,
        mobileNumber: String? = null,
        email: String? = null
    ): Response<OtpVerifyResponse> {
        val request = OtpVerifyRequest(
            mobileNumber = mobileNumber?.takeIf { it.isNotBlank() },
            mobileOtp = mobileOtp?.takeIf { it.isNotBlank() },
            email = email?.takeIf { it.isNotBlank() },
            emailOtp = emailOtp?.takeIf { it.isNotBlank() }
        )
        return api.verifyOtp(request)
    }

    suspend fun refreshToken(refreshToken: String): Response<RefreshTokenResponse> {
        val request = RefreshTokenRequest(refreshToken = refreshToken)
        return api.refreshToken(request)
    }

    suspend fun getMyProfile(token: String): Response<GetUserProfileResponse> {
        val bearerToken = if (token.startsWith("Bearer ")) token else "Bearer $token"
        return api.getMyProfile(bearerToken)
    }

    suspend fun updateProfile(token: String, request: UpdateProfileRequest): Response<UpdateProfileResponse> {
        val bearerToken = if (token.startsWith("Bearer ")) token else "Bearer $token"
        return api.updateProfile(bearerToken, request)
    }

    suspend fun updateAddress(token: String, request: UpdateAuthAddressRequest): Response<UpdateAuthAddressResponse> {
        val bearerToken = if (token.startsWith("Bearer ")) token else "Bearer $token"
        return api.updateAddress(bearerToken, request)
    }

    suspend fun logout(token: String): Response<ApiResponse<Unit>> {
        val bearerToken = if (token.startsWith("Bearer ")) token else "Bearer $token"
        return api.logout(bearerToken)
    }

    // --- Location Master Data Endpoints ---

    suspend fun getStates(): Response<List<StateItem>> {
        return api.getStates()
    }

    suspend fun getDistricts(stateId: Int): Response<List<DistrictItem>> {
        return api.getDistricts(stateId)
    }

    suspend fun getBlocks(districtId: Int): Response<List<BlockItem>> {
        return api.getBlocks(districtId)
    }

    suspend fun getPanchayats(blockId: Int): Response<List<PanchayatItem>> {
        return api.getPanchayats(blockId)
    }

    // --- Legacy Farmer Registration Wrapper ---
    suspend fun registerFarmer(
        firstName: String,
        lastName: String,
        mobileNumber: String,
        email: String,
        password: String,
        dob: String?,
        isMobileVerify: Boolean,
        isEmailVerify: Boolean,
        stateId: Int?,
        districtId: Int?,
        blockId: Int?,
        village: String?,
        lane1: String?,
        lane2: String?,
        pincode: String?,
        profileImage: MultipartBody.Part?
    ): Response<RegistrationResponse> {
        val signupReq = SignupRequest(
            firstName = firstName,
            lastName = lastName,
            farmerIdKccNo = null,
            countryCode = "+91",
            mobileNumber = mobileNumber,
            email = email.ifBlank { null },
            dateOfBirth = dob?.ifBlank { null },
            country = "India",
            state = "Odisha",
            district = "Khordha",
            blockOrTaluka = null,
            panchayatOrVillage = village?.ifBlank { null },
            addressLine1 = lane1 ?: "Main Road",
            addressLine2 = lane2?.ifBlank { null },
            pincode = pincode?.ifBlank { null },
            password = password,
            confirmPassword = password,
            deviceType = "android"
        )
        val loginRes = signup(signupReq)
        return RegistrationResponse(
            success = loginRes.body()?.success == true || loginRes.isSuccessful,
            message = loginRes.body()?.message ?: loginRes.body()?.error,
            userId = loginRes.body()?.user?.idString,
            accessToken = loginRes.body()?.accessToken,
            refreshToken = loginRes.body()?.refreshToken,
            user = loginRes.body()?.user,
            error = loginRes.body()?.error
        ).let { Response.success(it) }
    }
}
