package com.darhub.darhubpilot.data.network

import com.darhub.darhubpilot.data.auth.RefreshOutcome
import com.darhub.darhubpilot.data.auth.TokenManager
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import java.io.IOException

/**
 * Handles `401 Unauthorized` centrally: refreshes the access token and retries the original
 * request, so callers just get the final response and the pilot is not asked to log in again.
 *
 * Safety rules:
 *  - Requests that carried no Authorization header (login, registration, OTP) are never refreshed
 *    or retried: a 401 there means "wrong credentials", not "expired session".
 *  - A request is retried at most once: if the retry is also rejected, that 401 is returned.
 *  - The refresh call itself goes through a separate client without this authenticator,
 *    so it can never trigger another refresh.
 *  - Concurrent 401s share one refresh (see [TokenManager.refreshAccessToken]).
 *  - If the refresh token is rejected the session is cleared and the 401 is returned; if the
 *    backend is merely unreachable the session is kept and an IOException is raised, so the
 *    pilot sees a network problem and is not logged out because of a bad connection.
 */
class TokenAuthenticator(private val tokenManager: TokenManager) : Authenticator {

    override fun authenticate(route: Route?, response: Response): Request? {
        val request = response.request

        val failedHeader = request.header("Authorization") ?: return null // public endpoint, nothing to refresh
        if (responseCount(response) >= 2) return null                       // already retried once

        val failedToken = failedHeader.removePrefix("Bearer ").trim()

        return when (val outcome = tokenManager.refreshAccessToken(failedToken)) {
            is RefreshOutcome.Refreshed ->
                request.newBuilder().header("Authorization", "Bearer ${outcome.accessToken}").build()
            RefreshOutcome.SessionExpired, RefreshOutcome.NoSession -> null
            RefreshOutcome.TransientFailure -> throw IOException("Could not refresh the session: backend unreachable")
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}
