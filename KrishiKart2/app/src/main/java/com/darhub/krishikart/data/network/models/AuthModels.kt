package com.darhub.krishikart.data.network.models

import com.google.gson.annotations.SerializedName

// --- OTP Models ---

data class OtpSendRequest(
    @SerializedName("mobile_number") val mobileNumber: String? = null,
    @SerializedName("email") val email: String? = null
)

data class OtpSendResponse(
    @SerializedName("success") val success: Boolean = true,
    @SerializedName("message") val message: String? = null,
    @SerializedName(value = "bypass_otp", alternate = ["bypassOtp"]) val bypassOtp: String? = null,
    @SerializedName(value = "devOtps", alternate = ["dev_otps", "devOtp", "otps", "data"]) val devOtps: DevOtps? = null,
    @SerializedName(value = "devMobileOtp", alternate = ["dev_mobile_otp", "mobileOtp", "mobile_otp", "otp", "mobileOtpCode"]) val directMobileOtp: String? = null,
    @SerializedName(value = "devEmailOtp", alternate = ["dev_email_otp", "emailOtp", "email_code"]) val directEmailOtp: String? = null,
    @SerializedName("error") val error: String? = null
) {
    val extractedMobileOtp: String?
        get() = bypassOtp ?: directMobileOtp ?: devOtps?.mobileOtp

    val extractedEmailOtp: String?
        get() = directEmailOtp ?: devOtps?.emailOtp ?: bypassOtp
}

data class DevOtps(
    @SerializedName(value = "mobileOtp", alternate = ["mobile_otp", "mobile", "mobile_code"]) val mobileOtp: String? = null,
    @SerializedName(value = "emailOtp", alternate = ["email_otp", "email", "email_code"]) val emailOtp: String? = null
)

data class OtpVerifyRequest(
    @SerializedName("mobile_number") val mobileNumber: String? = null,
    @SerializedName("mobile_otp") val mobileOtp: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName("email_otp") val emailOtp: String? = null
)

data class OtpVerifyResponse(
    @SerializedName("success") val success: Boolean = true,
    @SerializedName("message") val message: String? = null,
    @SerializedName(value = "verified", alternate = ["isVerified"]) val verified: Boolean? = true,
    @SerializedName("isMobileVerify") val isMobileVerify: Boolean? = false,
    @SerializedName("isEmailVerify") val isEmailVerify: Boolean? = false,
    @SerializedName("error") val error: String? = null
)

// --- Location Master Data Models ---

data class StateItem(
    @SerializedName("id") val id: Int,
    @SerializedName("state_name") val stateName: String
) {
    override fun toString(): String = stateName
}

data class DistrictItem(
    @SerializedName("id") val id: Int,
    @SerializedName("district_name") val districtName: String
) {
    override fun toString(): String = districtName
}

data class BlockItem(
    @SerializedName("id") val id: Int,
    @SerializedName("block_name") val blockName: String
) {
    override fun toString(): String = blockName
}

data class PanchayatItem(
    @SerializedName("id") val id: Int,
    @SerializedName("panchayat_name") val panchayatName: String
) {
    override fun toString(): String = panchayatName
}

// --- Login & Authentication Models (Alakab's API Guide) ---

data class SignupRequest(
    @SerializedName("first_name") val firstName: String,
    @SerializedName("last_name") val lastName: String,
    @SerializedName("farmer_id_kcc_no") val farmerIdKccNo: String? = null,
    @SerializedName("country_code") val countryCode: String? = "+91",
    @SerializedName("mobile_number") val mobileNumber: String,
    @SerializedName("email") val email: String? = null,
    @SerializedName("date_of_birth") val dateOfBirth: String? = null,
    @SerializedName("country") val country: String? = "India",
    @SerializedName("state") val state: String,
    @SerializedName("district") val district: String,
    @SerializedName("block_or_taluka") val blockOrTaluka: String? = null,
    @SerializedName("panchayat_or_village") val panchayatOrVillage: String? = null,
    @SerializedName("address_line_1") val addressLine1: String,
    @SerializedName("address_line_2") val addressLine2: String? = null,
    @SerializedName("pincode") val pincode: String? = null,
    @SerializedName("password") val password: String,
    @SerializedName("confirm_password") val confirmPassword: String? = password,
    @SerializedName("device_type") val deviceType: String? = "android",
    @SerializedName("device_token") val deviceToken: String? = null
)

data class LoginRequest(
    @SerializedName("identifier") val identifier: String,
    @SerializedName("password") val password: String,
    @SerializedName("device_type") val deviceType: String? = "android",
    @SerializedName("device_token") val deviceToken: String? = null,
    // Alternate fields for legacy backends
    @SerializedName("emailOrPhone") val emailOrPhone: String? = identifier,
    @SerializedName("email") val email: String? = identifier,
    @SerializedName("phone") val phone: String? = identifier,
    @SerializedName("mobile_number") val mobileNumber: String? = identifier
)

data class LoginResponse(
    @SerializedName("success") val success: Boolean? = true,
    @SerializedName("message") val message: String? = null,
    @SerializedName(value = "accessToken", alternate = ["token", "access_token"]) val accessToken: String? = null,
    @SerializedName(value = "refreshToken", alternate = ["refresh_token"]) val refreshToken: String? = null,
    @SerializedName(value = "expiry_time", alternate = ["expiryTime", "expires_at", "expiresIn"]) val expiryTime: String? = null,
    @SerializedName(value = "refresh_expiry_time", alternate = ["refreshExpiryTime", "refresh_expires_at"]) val refreshExpiryTime: String? = null,
    @SerializedName("user") val user: User? = null,
    @SerializedName("error") val error: String? = null
) {
    val token: String? get() = accessToken
}

data class RefreshTokenRequest(
    @SerializedName(value = "refreshToken", alternate = ["token", "refresh_token"]) val refreshToken: String
)

data class RefreshTokenResponse(
    @SerializedName("success") val success: Boolean? = true,
    @SerializedName("message") val message: String? = null,
    @SerializedName(value = "accessToken", alternate = ["token", "access_token"]) val accessToken: String? = null,
    @SerializedName(value = "refreshToken", alternate = ["refresh_token"]) val refreshToken: String? = null,
    @SerializedName(value = "expiry_time", alternate = ["expiryTime", "expires_at", "expiresIn"]) val expiryTime: String? = null,
    @SerializedName(value = "refresh_expiry_time", alternate = ["refreshExpiryTime", "refresh_expires_at"]) val refreshExpiryTime: String? = null,
    @SerializedName("error") val error: String? = null
) {
    val token: String? get() = accessToken
}

data class User(
    @SerializedName(value = "id", alternate = ["_id", "userId", "user_id"]) val id: Any? = null,
    @SerializedName(value = "first_name", alternate = ["firstName", "full_name", "fullName"]) val firstName: String? = null,
    @SerializedName(value = "last_name", alternate = ["lastName"]) val lastName: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName(value = "mobile_number", alternate = ["mobileNumber", "phone"]) val mobileNumber: String? = null,
    @SerializedName("farmer_id_kcc_no") val farmerIdKccNo: String? = null,
    @SerializedName("country_code") val countryCode: String? = null,
    @SerializedName(value = "date_of_birth", alternate = ["dob", "dateOfBirth"]) val dateOfBirth: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("username") val username: String? = null,
    @SerializedName("address") val address: AuthAddress? = null
) {
    val idString: String
        get() = id?.toString() ?: ""
}

data class AuthAddress(
    @SerializedName("id") val id: Any? = null,
    @SerializedName("country") val country: String? = "India",
    @SerializedName("state") val state: String? = null,
    @SerializedName("district") val district: String? = null,
    @SerializedName("block_or_taluka") val blockOrTaluka: String? = null,
    @SerializedName("panchayat_or_village") val panchayatOrVillage: String? = null,
    @SerializedName("address_line_1") val addressLine1: String? = null,
    @SerializedName("address_line_2") val addressLine2: String? = null,
    @SerializedName("pincode") val pincode: String? = null
)

data class GetUserProfileResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String? = null,
    @SerializedName("user") val user: User? = null
)

data class UpdateProfileRequest(
    @SerializedName("first_name") val firstName: String? = null,
    @SerializedName("last_name") val lastName: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName("mobile_number") val mobileNumber: String? = null,
    @SerializedName("farmer_id_kcc_no") val farmerIdKccNo: String? = null,
    @SerializedName("date_of_birth") val dateOfBirth: String? = null,
    @SerializedName("country_code") val countryCode: String? = null,
    @SerializedName("gender") val gender: String? = null,
    @SerializedName("marital_status") val maritalStatus: String? = null,
    @SerializedName("education") val education: String? = null,
    @SerializedName("occupation") val occupation: String? = null
)

data class UpdateProfileResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String? = null,
    @SerializedName("user") val user: User? = null
)

data class UpdateAuthAddressRequest(
    @SerializedName("country") val country: String? = "India",
    @SerializedName("state") val state: String? = null,
    @SerializedName("district") val district: String? = null,
    @SerializedName("block_or_taluka") val blockOrTaluka: String? = null,
    @SerializedName("panchayat_or_village") val panchayatOrVillage: String? = null,
    @SerializedName("address_line_1") val addressLine1: String? = null,
    @SerializedName("address_line_2") val addressLine2: String? = null,
    @SerializedName("pincode") val pincode: String? = null
)

data class UpdateAuthAddressResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String? = null,
    @SerializedName("address") val address: AuthAddress? = null
)

// --- Registration Models (Backward Compatibility) ---

data class JsonRegistrationRequest(
    @SerializedName("fullName") val fullName: String,
    @SerializedName("email") val email: String,
    @SerializedName("phone") val phone: String,
    @SerializedName("password") val password: String
)

data class RegistrationResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String?,
    @SerializedName(value = "user_id", alternate = ["_id", "userId", "id"]) val userId: Any? = null,
    @SerializedName(value = "accessToken", alternate = ["token", "access_token"]) val accessToken: String? = null,
    @SerializedName("refreshToken") val refreshToken: String? = null,
    @SerializedName(value = "expiry_time", alternate = ["expiryTime", "expires_at", "expiresIn"]) val expiryTime: String? = null,
    @SerializedName(value = "refresh_expiry_time", alternate = ["refreshExpiryTime", "refresh_expires_at"]) val refreshExpiryTime: String? = null,
    @SerializedName("user") val user: User? = null,
    @SerializedName("error") val error: String? = null
) {
    val token: String? get() = accessToken
}
