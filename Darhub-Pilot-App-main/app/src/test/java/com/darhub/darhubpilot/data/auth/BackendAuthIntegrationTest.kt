package com.darhub.darhubpilot.data.auth

import com.darhub.darhubpilot.data.model.PilotProfile
import com.darhub.darhubpilot.data.network.ApiClient
import com.darhub.darhubpilot.data.network.RetrofitTokenRefresher
import kotlinx.coroutines.async
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

/**
 * Runs the production auth stack (ApiClient, interceptor, authenticator, TokenManager, AuthRepository)
 * against a REAL Darhub backend. Skipped unless DARHUB_IT_BASE_URL is set, e.g.
 *
 *   DARHUB_IT_BASE_URL=http://localhost:5678/ ./gradlew :app:testDebugUnitTest --tests '*BackendAuthIntegrationTest*'
 *
 * It registers a throw-away pilot each run (unique e-mail/mobile).
 */
class BackendAuthIntegrationTest {

    private val baseUrl: String? = System.getenv("DARHUB_IT_BASE_URL")

    private class CountingRefresher(private val delegate: TokenRefresher) : TokenRefresher {
        val calls = AtomicInteger()
        override fun refresh(refreshToken: String): RefreshApiResult { calls.incrementAndGet(); return delegate.refresh(refreshToken) }
    }

    private class ProfileSink : ProfileStore {
        var saved: PilotProfile? = null
        override fun save(profile: PilotProfile) { saved = profile }
        override fun clear() { saved = null }
    }

    private class Stack(baseUrl: String) {
        val storage = InMemoryTokenStorage()
        val refresher = CountingRefresher(RetrofitTokenRefresher(baseUrl, ApiClient.createRefreshClient(false)))
        val expiredEvents = AtomicInteger()
        val manager = TokenManager(storage, refresher, onSessionExpired = { expiredEvents.incrementAndGet() })
        val profiles = ProfileSink()
        val api = ApiClient.createApiService(baseUrl, ApiClient.createClient(manager, false))
        val repo = AuthRepository(api, manager, profiles) { _ -> RegistrationPayload(emptyMap(), emptyList()) }
    }

    // the real registration payload factory needs Android's ContentResolver; here the text-only form is enough
    private fun textOnlyRepo(stack: Stack) = AuthRepository(stack.api, stack.manager, stack.profiles, RegistrationFactoryForTests)

    private object RegistrationFactoryForTests : RegistrationFactory {
        override fun build(form: PilotRegistrationForm): RegistrationPayload {
            fun t(v: String) = v.toRequestBody("text/plain; charset=utf-8".toMediaTypeOrNull())
            return RegistrationPayload(
                mapOf(
                    "first_name" to t(form.firstName), "last_name" to t(form.lastName), "email" to t(form.email),
                    "mobile_number" to t(form.mobile), "password" to t(form.password),
                    "isverifyEmail" to t("true"), "isMobileVerify" to t("false")
                ),
                emptyList()
            )
        }
    }

    private fun uniqueForm(): PilotRegistrationForm {
        val n = System.currentTimeMillis().toString().takeLast(8)
        return PilotRegistrationForm("Itest", "Pilot$n", "itest.pilot.$n@example.com", "96$n", "Secret@123", null, null, null, emptyMap())
    }

    @Test fun `full auth lifecycle against the real backend`() = runBlocking {
        assumeTrue("set DARHUB_IT_BASE_URL to run", baseUrl != null)
        val s = Stack(baseUrl!!)
        val repo = textOnlyRepo(s)
        val form = uniqueForm()

        // 1. registration succeeds and ends in a full session (access + refresh token)
        val registered = repo.registerAndLogin(form)
        assertTrue("registration/login failed: $registered", registered is AuthResult.Success)
        val profile = (registered as AuthResult.Success).value
        assertEquals("Itest ${form.lastName}", profile.name)
        assertEquals(form.email, profile.email)
        assertEquals(profile, s.profiles.saved)
        val firstAccess = s.manager.getAccessToken()!!
        val firstRefresh = s.manager.getRefreshToken()!!
        assertTrue("tokens are readable JWTs", JwtUtils.expiresAtMillis(firstAccess) != null && JwtUtils.expiresAtMillis(firstRefresh) != null)

        // 2. duplicate registration is a Conflict with the backend's message
        val duplicate = textOnlyRepo(Stack(baseUrl)).registerAndLogin(form)
        assertEquals(AuthErrorKind.Conflict, (duplicate as AuthResult.Failure).error.kind)

        // 3. wrong password / unknown user
        assertEquals(AuthErrorKind.InvalidCredentials, (Stack(baseUrl).repo.login(form.email, "wrong") as AuthResult.Failure).error.kind)
        assertEquals(AuthErrorKind.AccountNotFound, (Stack(baseUrl).repo.login("nobody.here@example.com", "x") as AuthResult.Failure).error.kind)

        // 4. a farmer account is refused by the pilot app
        val farmerResult = Stack(baseUrl).repo.login("fresh.farmer.1004@example.com", "Farmer@Fresh#2026")
        assertEquals(AuthErrorKind.NotAPilot, (farmerResult as AuthResult.Failure).error.kind)

        // 5. app restart: stored session is restored through the Me API
        val restarted = Stack(baseUrl).also { it.storage.save(StoredTokens(firstAccess, firstRefresh)) }
        assertTrue(restarted.repo.restoreSession() is RestoreResult.Authenticated)
        assertEquals("a valid access token needs no refresh", 0, restarted.refresher.calls.get())

        // 6. access token rejected by the server (valid-looking but wrong signature): refreshed automatically,
        //    request retried, and the refresh token ROTATES
        val bogusButUnexpired = fakeJwt(nowSeconds() + 3600, "forged")
        val s2 = Stack(baseUrl).also { it.storage.save(StoredTokens(bogusButUnexpired, firstRefresh)) }
        assertTrue(s2.repo.restoreSession() is RestoreResult.Authenticated)
        assertEquals(1, s2.refresher.calls.get())
        val rotated = s2.storage.tokens!!
        assertNotEquals(bogusButUnexpired, rotated.accessToken)
        assertNotEquals("refresh token rotated", firstRefresh, rotated.refreshToken)

        // 7. six concurrent calls with a rejected token cause exactly ONE refresh
        val s3 = Stack(baseUrl).also { it.storage.save(StoredTokens(bogusButUnexpired, rotated.refreshToken)) }
        val codes = (1..6).map { async(kotlinx.coroutines.Dispatchers.IO) { s3.api.me().code() } }.awaitAll()
        assertTrue("all calls succeeded: $codes", codes.all { it == 200 })
        assertEquals("single refresh for concurrent 401s", 1, s3.refresher.calls.get())

        // 8. invalid refresh token: session is cleared, logout is signalled, the pilot lands on login
        val s4 = Stack(baseUrl).also { it.storage.save(StoredTokens(fakeJwt(nowSeconds() + 3600, "a"), fakeJwt(nowSeconds() + 3600, "r"))) }
        assertEquals(RestoreResult.NotAuthenticated, s4.repo.restoreSession())
        assertNull(s4.storage.tokens)
        assertEquals(1, s4.expiredEvents.get())

        // 9. logout wipes everything
        s3.repo.logout()
        assertNull(s3.storage.tokens); assertNull(s3.profiles.saved)
        assertEquals(RestoreResult.NotAuthenticated, s3.repo.restoreSession())

        // 10. registration input errors come back as readable validation messages
        val bad = uniqueForm().copy(mobile = "123")
        val badResult = textOnlyRepo(Stack(baseUrl)).registerAndLogin(bad)
        val badError = (badResult as AuthResult.Failure).error
        assertEquals(AuthErrorKind.Validation, badError.kind)
        assertEquals("Mobile number must be exactly 10 digits", badError.serverMessage)
    }
}
