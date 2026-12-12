package com.darhub.darhubpilot.data.auth

import com.darhub.darhubpilot.data.model.LoginRequest
import com.darhub.darhubpilot.data.model.MeResponse
import com.darhub.darhubpilot.data.model.PilotProfile
import com.darhub.darhubpilot.data.model.SendOtpRequest
import com.darhub.darhubpilot.data.model.VerifyOtpRequest
import com.darhub.darhubpilot.data.network.DarhubApiService
import retrofit2.Response

/** Where the signed-in pilot's display details are cached for the screens (name, e-mail, phone). */
interface ProfileStore {
    fun save(profile: PilotProfile)
    fun clear()
}

sealed interface RestoreResult {
    data class Authenticated(val profile: PilotProfile) : RestoreResult
    object NotAuthenticated : RestoreResult
    /** A session exists but the backend could not be reached; keep it and let the pilot in with cached details. */
    object Offline : RestoreResult
}

/**
 * The one place the UI goes to for authentication:
 *
 *   UI -> AuthRepository -> DarhubApiService -> interceptor/authenticator -> TokenManager
 *
 * Nothing here knows about tokens beyond handing them to [TokenManager]; nothing here touches UI.
 */
/** A code was sent: the debug hint (non-production only) and the wait before "Resend" is allowed. */
data class OtpSent(val devHint: String?, val resendAfterSeconds: Int)

/** Used only when an older backend does not say; the server's `resend_after_seconds` wins. */
const val DEFAULT_RESEND_SECONDS = 30

class AuthRepository(
    private val api: DarhubApiService,
    private val tokenManager: TokenManager,
    private val profileStore: ProfileStore,
    private val registrationFactory: RegistrationFactory
) {

    /** Signs in with e-mail or mobile number, then loads and checks the pilot profile. */
    suspend fun login(identifier: String, password: String): AuthResult<PilotProfile> {
        val response = call(AuthOperation.Login) { api.login(LoginRequest(identifier.trim(), password)) }
        val body = when (response) {
            is AuthResult.Failure -> return response
            is AuthResult.Success -> response.value
        }
        val access = body.token
        val refresh = body.refreshToken
        if (!body.success || access.isNullOrBlank() || refresh.isNullOrBlank()) {
            return AuthResult.Failure(AuthError(AuthErrorKind.Unknown, body.message))
        }

        tokenManager.saveTokens(access, refresh)

        return when (val profile = loadProfile()) {
            is AuthResult.Success -> profile
            is AuthResult.Failure -> {
                tokenManager.clearTokens() // never leave half a session behind
                profile
            }
        }
    }

    /**
     * Step 1 of registration: e-mail a one-time code. [OtpSent.devHint] is the code on non-production backends
     * (debug aid); [OtpSent.resendAfterSeconds] is how long the app must wait before offering "Resend".
     */
    suspend fun sendRegistrationOtp(email: String): AuthResult<OtpSent> =
        when (val r = call(AuthOperation.Otp) { api.sendOtp(SendOtpRequest(email.trim())) }) {
            is AuthResult.Success -> AuthResult.Success(
                OtpSent(r.value.devOtps?.emailOtp, r.value.resendAfterSeconds ?: DEFAULT_RESEND_SECONDS)
            )
            is AuthResult.Failure -> r
        }

    suspend fun verifyRegistrationOtp(email: String, otp: String): AuthResult<Unit> =
        when (val r = call(AuthOperation.Otp) { api.verifyOtp(VerifyOtpRequest(email.trim(), otp.trim())) }) {
            is AuthResult.Success -> AuthResult.Success(Unit)
            is AuthResult.Failure -> r
        }

    /**
     * Creates the pilot account, then signs in. The registration endpoint only returns an access
     * token, so a normal login is used to obtain the refresh token and run the standard session setup.
     */
    suspend fun registerAndLogin(form: PilotRegistrationForm): AuthResult<PilotProfile> {
        val payload = registrationFactory.build(form)
        val registered = call(AuthOperation.Register) { api.registerPilot(payload.fields, payload.files) }
        if (registered is AuthResult.Failure) return registered

        return when (val login = login(form.email, form.password)) {
            is AuthResult.Success -> login
            is AuthResult.Failure ->
                AuthResult.Failure(login.error.copy(kind = AuthErrorKind.PostRegistrationLogin))
        }
    }

    /**
     * Restores the session at app start:
     *  valid access token -> verify it with the Me API;
     *  expired access token but valid refresh token -> refresh, then Me API;
     *  nothing usable -> clear stale credentials.
     */
    suspend fun restoreSession(): RestoreResult {
        if (!tokenManager.hasValidSession()) {
            tokenManager.clearTokens()
            profileStore.clear()
            return RestoreResult.NotAuthenticated
        }

        if (!tokenManager.hasValidAccessToken()) {
            when (tokenManager.refreshAccessToken(failedAccessToken = null)) {
                is RefreshOutcome.Refreshed -> Unit
                RefreshOutcome.TransientFailure -> return RestoreResult.Offline
                RefreshOutcome.SessionExpired, RefreshOutcome.NoSession -> {
                    profileStore.clear()
                    return RestoreResult.NotAuthenticated
                }
            }
        }

        return when (val profile = loadProfile()) {
            is AuthResult.Success -> RestoreResult.Authenticated(profile.value)
            is AuthResult.Failure -> when (profile.error.kind) {
                AuthErrorKind.Network, AuthErrorKind.ServerUnreachable, AuthErrorKind.Timeout, AuthErrorKind.Server, AuthErrorKind.TooManyRequests ->
                    RestoreResult.Offline
                else -> {
                    tokenManager.clearTokens()
                    profileStore.clear()
                    RestoreResult.NotAuthenticated
                }
            }
        }
    }

    /**
     * Ends the session on this device: tokens and cached profile are wiped, so protected calls can
     * no longer send credentials. The backend has no logout/revoke endpoint, so there is nothing to
     * call; the refresh token stays valid server-side until it expires (7 days).
     */
    fun logout() {
        tokenManager.clearTokens()
        profileStore.clear()
    }

    /** Me API: confirms the session is valid, that the account is a pilot, and caches the details. */
    private suspend fun loadProfile(): AuthResult<PilotProfile> {
        val me = when (val r = call(AuthOperation.Profile) { api.me() }) {
            is AuthResult.Failure -> return r
            is AuthResult.Success -> r.value
        }
        val user = me.user ?: return AuthResult.Failure(AuthError(AuthErrorKind.Unknown))

        if (user.userType != PILOT_USER_TYPE) return AuthResult.Failure(AuthError(AuthErrorKind.NotAPilot))

        val profile = me.toPilotProfile()
        profileStore.save(profile)
        return AuthResult.Success(profile)
    }

    private fun MeResponse.toPilotProfile(): PilotProfile {
        val user = checkNotNull(user)
        val name = listOfNotNull(user.profile?.firstName, user.profile?.lastName)
            .joinToString(" ").trim()
            .ifEmpty { user.username.orEmpty() }
        return PilotProfile(user.id, name, user.email.orEmpty(), user.mobileNumber.orEmpty())
    }

    private suspend fun <T> call(operation: AuthOperation, block: suspend () -> Response<T>): AuthResult<T> =
        safeApiCall(operation, block)

    companion object {
        /** The backend gives pilots user_type 2 at registration (farmers are 3). */
        const val PILOT_USER_TYPE = 2
    }
}
