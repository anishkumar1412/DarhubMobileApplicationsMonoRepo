package com.darhub.darhubpilot.data.auth

import com.darhub.darhubpilot.data.model.*
import com.darhub.darhubpilot.data.UnimplementedApi
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Response
import java.io.IOException

class AuthRepositoryTest {

    private fun errorBody(json: String) = json.toResponseBody("application/json".toMediaType())

    private class FakeApi : UnimplementedApi() {
        var loginResponse: () -> Response<LoginResponse> = { error() }
        var meResponse: () -> Response<MeResponse> = { error() }
        var registerResponse: () -> Response<RegisterResponse> = { error() }
        var otpSend: () -> Response<SendOtpResponse> = { error() }
        var otpVerify: () -> Response<ApiMessage> = { error() }
        var registerCalls = 0
        var loginCalls = 0

        override suspend fun login(request: LoginRequest) = run { loginCalls++; loginResponse() }
        override suspend fun me() = meResponse()
        override suspend fun sendOtp(request: SendOtpRequest) = otpSend()
        override suspend fun verifyOtp(request: VerifyOtpRequest) = otpVerify()
        override suspend fun registerPilot(fields: Map<String, RequestBody>, files: List<MultipartBody.Part>) =
            run { registerCalls++; registerResponse() }

        companion object { fun <T> error(): Response<T> = throw IllegalStateException("not stubbed") }
    }

    private class FakeProfileStore : ProfileStore {
        var saved: PilotProfile? = null
        var cleared = 0
        override fun save(profile: PilotProfile) { saved = profile }
        override fun clear() { saved = null; cleared++ }
    }

    private class Fixture(initial: StoredTokens? = null, refresher: TokenRefresher = TokenRefresher { RefreshApiResult.Rejected }) {
        val api = FakeApi()
        val storage = InMemoryTokenStorage(initial)
        val profiles = FakeProfileStore()
        val manager = TokenManager(storage, refresher)
        val repo = AuthRepository(api, manager, profiles) { _ -> RegistrationPayload(emptyMap(), emptyList()) }
    }

    private fun me(userType: Int?) = Response.success(MeResponse(true, MeUser(7, "p@x.com", "p", "9876543210", userType, MeProfile("Anil", "Kumar"))))
    private fun loginOk() = Response.success(LoginResponse(true, "ok", validJwt("a"), validJwt("r"), AuthUser(7, "p@x.com", "p", 2)))
    private val form = PilotRegistrationForm("Anil", "Kumar", "p@x.com", "9876543210", "Secret@123", null, null, null, emptyMap())

    // ---------- login ----------

    @Test fun `login saves both tokens, loads the pilot and caches the profile`() = runBlocking {
        val f = Fixture()
        f.api.loginResponse = { loginOk() }; f.api.meResponse = { me(2) }

        val result = f.repo.login(" p@x.com ", "Secret@123")

        val profile = (result as AuthResult.Success).value
        assertEquals(PilotProfile(7, "Anil Kumar", "p@x.com", "9876543210"), profile)
        assertNotNull(f.manager.getAccessToken()); assertNotNull(f.manager.getRefreshToken())
        assertEquals(profile, f.profiles.saved)
    }

    @Test fun `a farmer account is refused and leaves no tokens behind`() = runBlocking {
        val f = Fixture()
        f.api.loginResponse = { loginOk() }; f.api.meResponse = { me(3) }

        val result = f.repo.login("farmer@x.com", "pw")

        assertEquals(AuthErrorKind.NotAPilot, (result as AuthResult.Failure).error.kind)
        assertNull(f.storage.tokens); assertNull(f.profiles.saved)
    }

    @Test fun `wrong password is InvalidCredentials and stores nothing`() = runBlocking {
        val f = Fixture()
        f.api.loginResponse = { Response.error(401, errorBody("""{"success":false,"message":"Invalid password"}""")) }

        val error = (f.repo.login("p@x.com", "bad") as AuthResult.Failure).error

        assertEquals(AuthErrorKind.InvalidCredentials, error.kind)
        assertNull(f.storage.tokens)
    }

    @Test fun `unknown user is AccountNotFound`() = runBlocking {
        val f = Fixture()
        f.api.loginResponse = { Response.error(404, errorBody("""{"success":false,"message":"User not found"}""")) }
        assertEquals(AuthErrorKind.AccountNotFound, (f.repo.login("x@x.com", "pw") as AuthResult.Failure).error.kind)
    }

    @Test fun `login while the server cannot be reached is a ServerUnreachable error`() = runBlocking {
        val f = Fixture()
        f.api.loginResponse = { throw IOException("no route") }
        assertEquals(AuthErrorKind.ServerUnreachable, (f.repo.login("p@x.com", "pw") as AuthResult.Failure).error.kind)
    }

    @Test fun `if loading the profile fails right after login the tokens are discarded`() = runBlocking {
        val f = Fixture()
        f.api.loginResponse = { loginOk() }
        f.api.meResponse = { throw IOException("dropped") }

        assertTrue(f.repo.login("p@x.com", "pw") is AuthResult.Failure)
        assertNull(f.storage.tokens)
    }

    // ---------- registration ----------

    @Test fun `registration then login gives a full session`() = runBlocking {
        val f = Fixture()
        f.api.registerResponse = { Response.success(RegisterResponse(true, "ok", 7, validJwt())) }
        f.api.loginResponse = { loginOk() }; f.api.meResponse = { me(2) }

        assertTrue(f.repo.registerAndLogin(form) is AuthResult.Success)
        assertEquals(1, f.api.registerCalls); assertEquals(1, f.api.loginCalls)
        assertNotNull(f.manager.getRefreshToken())
    }

    @Test fun `duplicate account is a Conflict and no login is attempted`() = runBlocking {
        val f = Fixture()
        f.api.registerResponse = { Response.error(400, errorBody("""{"success":false,"error":"User already exists with this email"}""")) }

        val error = (f.repo.registerAndLogin(form) as AuthResult.Failure).error

        assertEquals(AuthErrorKind.Conflict, error.kind)
        assertEquals("User already exists with this email", error.serverMessage)
        assertEquals(0, f.api.loginCalls)
    }

    @Test fun `account created but auto sign-in failed is reported distinctly`() = runBlocking {
        val f = Fixture()
        f.api.registerResponse = { Response.success(RegisterResponse(true, "ok", 7, validJwt())) }
        f.api.loginResponse = { throw IOException("offline") }

        assertEquals(AuthErrorKind.PostRegistrationLogin, (f.repo.registerAndLogin(form) as AuthResult.Failure).error.kind)
    }

    // ---------- OTP ----------

    @Test fun `send otp returns the dev hint when the backend provides it`() = runBlocking {
        val f = Fixture()
        f.api.otpSend = { Response.success(SendOtpResponse(true, "sent", DevOtps("123456"), resendAfterSeconds = 45)) }
        val sent = (f.repo.sendRegistrationOtp("p@x.com") as AuthResult.Success).value
        assertEquals("123456", sent.devHint)
        assertEquals(45, sent.resendAfterSeconds)
    }

    @Test fun `wrong otp is a Validation error with the backend message`() = runBlocking {
        val f = Fixture()
        f.api.otpVerify = { Response.error(400, errorBody("""{"success":false,"error":"Invalid email OTP provided."}""")) }
        val error = (f.repo.verifyRegistrationOtp("p@x.com", "000000") as AuthResult.Failure).error
        assertEquals(AuthErrorKind.Validation, error.kind)
        assertEquals("Invalid email OTP provided.", error.serverMessage)
    }

    // ---------- restoreSession ----------

    @Test fun `no tokens means NotAuthenticated`() = runBlocking {
        val f = Fixture()
        assertEquals(RestoreResult.NotAuthenticated, f.repo.restoreSession())
    }

    @Test fun `valid access token is verified with the Me API`() = runBlocking {
        val f = Fixture(StoredTokens(validJwt("a"), validJwt("r")))
        f.api.meResponse = { me(2) }
        val result = f.repo.restoreSession()
        assertTrue(result is RestoreResult.Authenticated)
        assertEquals("Anil Kumar", f.profiles.saved?.name)
    }

    @Test fun `expired access token with a valid refresh token is refreshed first`() = runBlocking {
        var refreshCalls = 0
        val f = Fixture(StoredTokens(expiredJwt(), validJwt("r")), refresher = { refreshCalls++; RefreshApiResult.Success(validJwt("new-a"), validJwt("new-r")) })
        f.api.meResponse = { me(2) }

        assertTrue(f.repo.restoreSession() is RestoreResult.Authenticated)
        assertEquals(1, refreshCalls)
    }

    @Test fun `rejected refresh token at startup clears everything and shows login`() = runBlocking {
        val f = Fixture(StoredTokens(expiredJwt(), validJwt("r")), refresher = { RefreshApiResult.Rejected })
        assertEquals(RestoreResult.NotAuthenticated, f.repo.restoreSession())
        assertNull(f.storage.tokens)
    }

    @Test fun `expired refresh token clears stale credentials without any network call`() = runBlocking {
        val f = Fixture(StoredTokens(expiredJwt(), expiredJwt()), refresher = { fail("must not call the backend"); RefreshApiResult.Rejected })
        assertEquals(RestoreResult.NotAuthenticated, f.repo.restoreSession())
        assertNull(f.storage.tokens)
    }

    @Test fun `backend unreachable at startup keeps the session and lets the pilot in offline`() = runBlocking {
        val f = Fixture(StoredTokens(validJwt("a"), validJwt("r")))
        f.api.meResponse = { throw IOException("offline") }
        assertEquals(RestoreResult.Offline, f.repo.restoreSession())
        assertNotNull(f.storage.tokens)
    }

    @Test fun `refresh failing for network reasons at startup is Offline, not logged out`() = runBlocking {
        val f = Fixture(StoredTokens(expiredJwt(), validJwt("r")), refresher = { RefreshApiResult.TransientFailure })
        assertEquals(RestoreResult.Offline, f.repo.restoreSession())
        assertNotNull(f.storage.tokens)
    }

    @Test fun `a stored session of a non-pilot account is dropped at startup`() = runBlocking {
        val f = Fixture(StoredTokens(validJwt("a"), validJwt("r")))
        f.api.meResponse = { me(3) }
        assertEquals(RestoreResult.NotAuthenticated, f.repo.restoreSession())
        assertNull(f.storage.tokens)
    }

    // ---------- logout ----------

    @Test fun `logout clears tokens and cached profile`() = runBlocking {
        val f = Fixture(StoredTokens(validJwt("a"), validJwt("r")))
        f.profiles.saved = PilotProfile(7, "Anil", "p@x.com", "1")

        f.repo.logout()

        assertNull(f.storage.tokens); assertNull(f.profiles.saved)
        assertNull(f.manager.getAccessToken())
    }
}
