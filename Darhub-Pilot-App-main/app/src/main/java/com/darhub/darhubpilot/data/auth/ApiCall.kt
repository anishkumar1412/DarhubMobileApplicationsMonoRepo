package com.darhub.darhubpilot.data.auth

import com.darhub.darhubpilot.utils.NetworkMonitor
import retrofit2.Response

/**
 * Runs a Retrofit call and turns every outcome into an [AuthResult]: success with the body, or a failure with a
 * categorised [AuthError] (HTTP error mapped by status/message, offline/timeout mapped from the exception).
 * Coroutine cancellation is passed through untouched.
 *
 * When Android already reports no internet the call is not attempted: the pilot gets the "no internet" answer
 * immediately instead of waiting out the connect timeout.
 */
suspend fun <T> safeApiCall(operation: AuthOperation, block: suspend () -> Response<T>): AuthResult<T> = try {
    if (!NetworkMonitor.isOnline()) throw java.io.IOException("Device is offline")
    val response = block()
    val body = response.body()
    if (response.isSuccessful && body != null) {
        AuthResult.Success(body)
    } else {
        AuthResult.Failure(AuthErrorMapper.fromHttp(response.code(), response.errorBody()?.string(), operation))
    }
} catch (e: kotlinx.coroutines.CancellationException) {
    throw e
} catch (e: Exception) {
    AuthResult.Failure(AuthErrorMapper.fromThrowable(e, NetworkMonitor.isOnline()))
}
