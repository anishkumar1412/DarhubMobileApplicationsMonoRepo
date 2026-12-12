package com.darhub.darhubpilot.data.network

import com.darhub.darhubpilot.data.auth.TokenManager
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Marks an endpoint as public (login, registration, OTP). Add it with Retrofit's @Headers.
 * The marker never leaves the device: [AuthInterceptor] strips it.
 */
const val NO_AUTH_HEADER = "X-Darhub-No-Auth"
const val NO_AUTH = "$NO_AUTH_HEADER: true"

/**
 * Adds `Authorization: Bearer <access token>` to every request except those marked public,
 * so no API call has to attach a token itself. Public requests are explicitly stripped of any
 * Authorization header, so a stale token can never be sent to login/registration.
 */
class AuthInterceptor(private val tokenManager: TokenManager) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val isPublic = original.header(NO_AUTH_HEADER) != null
        val builder = original.newBuilder().removeHeader(NO_AUTH_HEADER)

        if (isPublic) {
            builder.removeHeader("Authorization")
        } else {
            tokenManager.getAccessToken()?.let { builder.header("Authorization", "Bearer $it") }
        }
        return chain.proceed(builder.build())
    }
}
