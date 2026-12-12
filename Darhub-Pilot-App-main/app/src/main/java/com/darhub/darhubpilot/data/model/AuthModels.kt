package com.darhub.darhubpilot.data.model

import com.google.gson.annotations.SerializedName

/**
 * Request/response shapes of the Darhub backend's auth endpoints.
 * Field names are exactly what the backend sends/accepts (see DarhubBackend authController / Admin.controller).
 */

// POST api/login
data class LoginRequest(
    @SerializedName("identifier") val identifier: String, // e-mail or 10-digit mobile number
    @SerializedName("password") val password: String
)

data class LoginResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("message") val message: String? = null,
    @SerializedName("token") val token: String? = null,              // access token (3 days)
    @SerializedName("refreshToken") val refreshToken: String? = null, // refresh token (7 days)
    @SerializedName("user") val user: AuthUser? = null
)

data class AuthUser(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("email") val email: String? = null,
    @SerializedName("username") val username: String? = null,
    @SerializedName("user_type") val userType: Int? = null
)

// POST api/refresh-token (refresh token sent as "Authorization: Bearer <refreshToken>")
// The backend rotates BOTH tokens on every refresh.
data class RefreshResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("message") val message: String? = null,
    @SerializedName("token") val token: String? = null,
    @SerializedName("refreshToken") val refreshToken: String? = null
)

// GET api/user/me
data class MeResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("user") val user: MeUser? = null
)

data class MeUser(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("email") val email: String? = null,
    @SerializedName("username") val username: String? = null,
    @SerializedName("mobile_number") val mobileNumber: String? = null,
    @SerializedName("user_type") val userType: Int? = null,
    @SerializedName("profile") val profile: MeProfile? = null
)

data class MeProfile(
    @SerializedName("first_name") val firstName: String? = null,
    @SerializedName("last_name") val lastName: String? = null
)

// POST api/otp/send-otp  /  api/otp/verify-otp
data class SendOtpRequest(
    @SerializedName("email") val email: String,
    @SerializedName("purpose") val purpose: String = "registration"
)

data class SendOtpResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("message") val message: String? = null,
    // only present when the backend runs outside production
    @SerializedName("dev_otps") val devOtps: DevOtps? = null,
    /** Seconds until a new code may be requested (the backend's OTP_RESEND_COOLDOWN_SECONDS). */
    @SerializedName("resend_after_seconds") val resendAfterSeconds: Int? = null
)

data class DevOtps(
    @SerializedName("email_otp") val emailOtp: String? = null
)

data class VerifyOtpRequest(
    @SerializedName("email") val email: String,
    @SerializedName("email_otp") val emailOtp: String
)

data class ApiMessage(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("message") val message: String? = null,
    @SerializedName("error") val error: String? = null
)

// POST api/user/pilot-registration (multipart). Only an access token comes back, no refresh token.
data class RegisterResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("message") val message: String? = null,
    @SerializedName("user_id") val userId: Int? = null,
    @SerializedName("token") val token: String? = null,
    @SerializedName("error") val error: String? = null
)

/** The signed-in pilot, as the rest of the app needs it. */
data class PilotProfile(
    val id: Int,
    val name: String,
    val email: String,
    val phone: String
)
