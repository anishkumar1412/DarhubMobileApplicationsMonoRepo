package com.darhub.darhubpilot.data.auth

/** What the backend said to a refresh attempt. */
sealed interface RefreshApiResult {
    data class Success(val accessToken: String, val refreshToken: String) : RefreshApiResult
    /** The refresh token is invalid, expired or its user is gone: the session cannot continue. */
    object Rejected : RefreshApiResult
    /** Network failure, timeout, 429 or 5xx: nothing is known about the token, so keep the session. */
    object TransientFailure : RefreshApiResult
}

/** Performs the blocking network call to POST api/refresh-token. */
fun interface TokenRefresher {
    fun refresh(refreshToken: String): RefreshApiResult
}

sealed interface RefreshOutcome {
    /** A usable access token (freshly issued, or issued meanwhile by a concurrent refresh). */
    data class Refreshed(val accessToken: String) : RefreshOutcome
    /** The session is over; tokens have been cleared and [TokenManager.onSessionExpired] fired. */
    object SessionExpired : RefreshOutcome
    /** There was no refresh token to use. */
    object NoSession : RefreshOutcome
    /** Could not reach the backend; tokens are kept so a later attempt can succeed. */
    object TransientFailure : RefreshOutcome
}

/**
 * The single owner of the login tokens: saving, reading, clearing and refreshing them.
 * UI code never touches tokens; the HTTP layer asks this class for them.
 *
 * Refresh is single-flight: when several requests hit 401 at once only the first one calls the
 * backend, the others wait on the lock and then reuse the token it obtained. This matters
 * because the backend rotates the refresh token, so a second concurrent refresh would be wasted
 * work and, once the backend enforces rotation, would log the pilot out.
 */
class TokenManager(
    private val storage: TokenStorage,
    private val refresher: TokenRefresher,
    private val onSessionExpired: () -> Unit = {},
    private val clock: () -> Long = System::currentTimeMillis
) {
    private val refreshLock = Any()

    fun saveTokens(accessToken: String, refreshToken: String) {
        storage.save(StoredTokens(accessToken, refreshToken))
    }

    fun getAccessToken(): String? = storage.load()?.accessToken

    fun getRefreshToken(): String? = storage.load()?.refreshToken

    fun clearTokens() {
        storage.clear()
    }

    /** True if the access token can still be sent as is. */
    fun hasValidAccessToken(): Boolean = !JwtUtils.isExpired(getAccessToken(), clock())

    /** True if a session can be restored: there is a refresh token and it has not expired. */
    fun hasValidSession(): Boolean {
        val tokens = storage.load() ?: return false
        return !JwtUtils.isExpired(tokens.refreshToken, clock())
    }

    /** Cheap "is anyone logged in" check for screens: any stored refresh token at all. */
    fun hasStoredSession(): Boolean = storage.load() != null

    /**
     * Gets a new access token using the refresh token.
     *
     * @param failedAccessToken the token the failed request was sent with. If the stored token is
     * already different, another caller has refreshed in the meantime and that token is reused
     * without a network call. Pass null to force a refresh (used at app start).
     */
    fun refreshAccessToken(failedAccessToken: String? = null): RefreshOutcome = synchronized(refreshLock) {
        val current = storage.load() ?: return RefreshOutcome.NoSession

        if (failedAccessToken != null && current.accessToken != failedAccessToken) {
            return RefreshOutcome.Refreshed(current.accessToken)
        }

        // An expired refresh token cannot work: don't bother the server, end the session now.
        if (JwtUtils.isExpired(current.refreshToken, clock(), skewMillis = 0)) {
            endSession()
            return RefreshOutcome.SessionExpired
        }

        when (val result = refresher.refresh(current.refreshToken)) {
            is RefreshApiResult.Success -> {
                // The backend rotated both tokens: persist the NEW refresh token too.
                storage.save(StoredTokens(result.accessToken, result.refreshToken))
                RefreshOutcome.Refreshed(result.accessToken)
            }
            RefreshApiResult.Rejected -> {
                endSession()
                RefreshOutcome.SessionExpired
            }
            RefreshApiResult.TransientFailure -> RefreshOutcome.TransientFailure
        }
    }

    private fun endSession() {
        storage.clear()
        onSessionExpired()
    }
}
