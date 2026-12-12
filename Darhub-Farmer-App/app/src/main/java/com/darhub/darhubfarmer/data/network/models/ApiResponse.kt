package com.darhub.darhubfarmer.data.network.models

import com.google.gson.annotations.SerializedName

data class ApiResponse<T>(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String?,
    @SerializedName("error") val error: String?,
    @SerializedName("data") val data: T? = null
)

data class RegistrationResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String?,
    @SerializedName("user_id") val userId: Int?,
    @SerializedName("token") val token: String?,
    @SerializedName("refreshToken") val refreshToken: String? = null,
    @SerializedName("error") val error: String?
)

data class OtpSendResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String?,
    @SerializedName("dev_otps") val devOtps: DevOtps?,
    /** false when the server cannot send SMS: the farmer verifies with the email code only. */
    @SerializedName("mobile_otp_required") val mobileOtpRequired: Boolean? = null,
    /** false when no email was given: only the mobile code is needed. */
    @SerializedName("email_otp_required") val emailOtpRequired: Boolean? = null,
    /** Seconds before "Resend" may be shown: configured on the server (OTP_RESEND_COOLDOWN_SECONDS). */
    @SerializedName("resend_after_seconds") val resendAfterSeconds: Int? = null,
    @SerializedName("expires_in_seconds") val expiresInSeconds: Int? = null,
    @SerializedName("sends_remaining") val sendsRemaining: Int? = null,
    @SerializedName("error") val error: String?
)

data class DevOtps(
    @SerializedName("email_otp") val emailOtp: String?,
    @SerializedName("mobile_otp") val mobileOtp: String?
)

data class OtpVerifyResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String?,
    @SerializedName("isMobileVerify") val isMobileVerify: Boolean?,
    @SerializedName("isEmailVerify") val isEmailVerify: Boolean?,
    @SerializedName("error") val error: String?
)

data class TokenResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String?,
    @SerializedName("token") val token: String,
    @SerializedName("refreshToken") val refreshToken: String
)

data class MeResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String?,
    @SerializedName("user") val user: UserData?
)

data class LoginResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String?,
    @SerializedName("token") val token: String?,
    @SerializedName("refreshToken") val refreshToken: String?,
    @SerializedName("user") val user: UserData?,
    @SerializedName("error") val error: String?
)

data class UserData(
    @SerializedName("id") val id: Int,
    @SerializedName("first_name") val firstName: String?,
    @SerializedName("last_name") val lastName: String?,
    @SerializedName("email") val email: String?,
    @SerializedName("mobile_number") val mobileNumber: String?,
    @SerializedName("username") val username: String?,
    @SerializedName("role") val role: Int?,
    @SerializedName("profile") val profile: UserProfileData?
)

data class UserProfileData(
    @SerializedName("first_name") val firstName: String?,
    @SerializedName("last_name") val lastName: String?,
    @SerializedName("user_image_url") val userImageUrl: String?
)
