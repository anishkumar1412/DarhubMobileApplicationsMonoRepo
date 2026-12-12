package com.darhub.darhubfarmer.data.repository

import com.darhub.darhubfarmer.data.network.RetrofitClient
import com.darhub.darhubfarmer.data.network.models.OtpSendResponse
import com.darhub.darhubfarmer.data.network.models.OtpVerifyResponse
import com.darhub.darhubfarmer.data.network.models.RegistrationResponse
import com.darhub.darhubfarmer.data.network.models.LoginResponse
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response

class UserRepository {

    private val apiService = RetrofitClient.apiService

    suspend fun sendOtp(email: String, mobileNumber: String): Response<OtpSendResponse> {
        val request = mutableMapOf<String, String>()
        if (email.isNotEmpty()) request["email"] = email
        if (mobileNumber.isNotEmpty()) request["mobile_number"] = mobileNumber
        return apiService.sendOtp(request)
    }

    suspend fun verifyOtp(
        email: String,
        mobileNumber: String,
        emailOtp: String,
        mobileOtp: String
    ): Response<OtpVerifyResponse> {
        val request = mutableMapOf<String, String>()
        if (email.isNotEmpty()) request["email"] = email
        if (mobileNumber.isNotEmpty()) request["mobile_number"] = mobileNumber
        if (emailOtp.isNotEmpty()) request["email_otp"] = emailOtp
        if (mobileOtp.isNotEmpty()) request["mobile_otp"] = mobileOtp
        return apiService.verifyOtp(request)
    }

    suspend fun login(emailOrPhone: String, password: String): Response<LoginResponse> {
        val request = mutableMapOf<String, String>()
        request["password"] = password
        if (emailOrPhone.contains("@")) {
            request["email"] = emailOrPhone
        } else {
            request["mobile_number"] = emailOrPhone
        }
        request["identifier"] = emailOrPhone
        return apiService.login(request)
    }

    suspend fun registerFarmer(
        firstName: String,
        lastName: String,
        mobileNumber: String,
        email: String,
        password: String,
        dob: String?,
        addressJson: String,
        profileImage: MultipartBody.Part?
    ): Response<RegistrationResponse> {
        return apiService.registerFarmer(
            firstName.toRequestBody(),
            lastName.toRequestBody(),
            mobileNumber.toRequestBody(),
            email.takeIf { it.isNotBlank() }?.toRequestBody(),
            password.toRequestBody(),
            dob?.toRequestBody(),
            "10".toRequestBody(), // role = 10 for farmer
            "true".toRequestBody(), // isverifyEmail  (ignored by the server, which checks its own OTP records)
            "true".toRequestBody(), // isMobileVerify (ignored as well)
            addressJson.toRequestBody(),
            profileImage
        )
    }
}
