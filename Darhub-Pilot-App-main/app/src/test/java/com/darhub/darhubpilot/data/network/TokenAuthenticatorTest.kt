package com.darhub.darhubpilot.data.network

import com.darhub.darhubpilot.data.auth.*
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * Runs the real OkHttp interceptor + authenticator + refresher against a tiny in-process HTTP server
 * that behaves like the Darhub backend (Bearer access token, rotating refresh endpoint).
 */
class TokenAuthenticatorTest {

    private lateinit var server: MiniHttpServer
    private lateinit var baseUrl: String

    // --- fake backend state ---
    private val protectedHits = AtomicInteger()
    private val refreshHits = AtomicInteger()
    private val loginHits = AtomicInteger()
    @Volatile private var validAccessToken = ""
    @Volatile private var refreshMode = "success"          // success | reject | error
    @Volatile private var alwaysUnauthorized = false
    @Volatile private var refreshDelayMs = 0L
    @Volatile private var lastLoginAuthHeader: String? = "unset"
    private val refreshTokensSeen = java.util.Collections.synchronizedList(mutableListOf<String>())
    private val newAccess get() = "access-after-refresh"
    private val newRefresh = validJwt("rotated-refresh")

    private val expiredEvents = AtomicInteger()
    private lateinit var storage: InMemoryTokenStorage
    private lateinit var tokenManager: TokenManager
    private lateinit var client: OkHttpClient

    @Before fun setUp() {
        server = MiniHttpServer { req ->
            when (req.path) {
                "/api/protected" -> {
                    protectedHits.incrementAndGet()
                    if (!alwaysUnauthorized && req.header("Authorization") == "Bearer $validAccessToken")
                        MiniHttpServer.Response(200, """{"ok":true}""")
                    else
                        MiniHttpServer.Response(401, """{"success":false,"code":"TOKEN_EXPIRED","message":"Invalid or expired access token."}""")
                }
                "/api/refresh-token" -> {
                    refreshHits.incrementAndGet()
                    refreshTokensSeen += req.header("Authorization").orEmpty()
                    if (refreshDelayMs > 0) Thread.sleep(refreshDelayMs)
                    when (refreshMode) {
                        "success" -> {
                            validAccessToken = newAccess
                            MiniHttpServer.Response(200, """{"success":true,"token":"$newAccess","refreshToken":"$newRefresh"}""")
                        }
                        "reject" -> MiniHttpServer.Response(401, """{"success":false,"code":"REFRESH_TOKEN_EXPIRED","message":"Invalid or expired refresh token."}""")
                        else -> MiniHttpServer.Response(500, """{"success":false,"message":"boom"}""")
                    }
                }
                "/api/login" -> {
                    loginHits.incrementAndGet()
                    lastLoginAuthHeader = req.header("Authorization")
                    MiniHttpServer.Response(401, """{"success":false,"message":"Invalid password"}""")
                }
                else -> MiniHttpServer.Response(404, "{}")
            }
        }
        server.start()
        baseUrl = "http://127.0.0.1:${server.port}/"

        validAccessToken = "access-v1"
        storage = InMemoryTokenStorage(StoredTokens("access-expired", validJwt("refresh-v1")))
        tokenManager = TokenManager(
            storage = storage,
            refresher = RetrofitTokenRefresher(baseUrl, ApiClient.createRefreshClient(debugLogging = false)),
            onSessionExpired = { expiredEvents.incrementAndGet() }
        )
        client = ApiClient.createClient(tokenManager, debugLogging = false)
    }

    @After fun tearDown() { server.stop() }

    private fun get(path: String) = client.newCall(Request.Builder().url(baseUrl + path.trimStart('/')).build()).execute()
    private fun post(path: String) = client.newCall(
        Request.Builder().url(baseUrl + path.trimStart('/')).header(NO_AUTH_HEADER, "true")
            .post(okhttp3.RequestBody.create(null, "{}")).build()
    ).execute()

    @Test fun `authenticated request automatically carries the stored access token`() {
        storage.save(StoredTokens(validAccessToken, validJwt()))
        get("/api/protected").use { assertEquals(200, it.code) }
        assertEquals(1, protectedHits.get())
        assertEquals(0, refreshHits.get())
    }

    @Test fun `expired access token is refreshed and the request retried once with the new token`() {
        get("/api/protected").use { assertEquals(200, it.code) }

        assertEquals("one failed attempt + exactly one retry", 2, protectedHits.get())
        assertEquals(1, refreshHits.get())
        assertEquals(StoredTokens(newAccess, newRefresh), storage.tokens)               // rotated tokens persisted
        assertEquals("refresh token sent as Bearer", true, refreshTokensSeen.single().startsWith("Bearer "))
        // the next call uses the new token directly, no refresh
        get("/api/protected").use { assertEquals(200, it.code) }
        assertEquals(1, refreshHits.get())
    }

    @Test fun `eight simultaneous requests with an expired token trigger only one refresh`() {
        refreshDelayMs = 250
        val n = 8
        val start = CountDownLatch(1)
        val pool = Executors.newFixedThreadPool(n)
        val results = (1..n).map { pool.submit<Int> { start.await(); get("/api/protected").use { r -> r.code } } }
        start.countDown()
        val codes = results.map { it.get(15, TimeUnit.SECONDS) }
        pool.shutdown()

        assertTrue("every request succeeds", codes.all { it == 200 })
        assertEquals("a single refresh call", 1, refreshHits.get())
    }

    @Test fun `rejected refresh token clears the session, signals logout and does not loop`() {
        refreshMode = "reject"
        get("/api/protected").use { assertEquals("caller receives the 401", 401, it.code) }

        assertEquals(1, refreshHits.get())
        assertEquals(1, expiredEvents.get())
        assertNull(storage.tokens)

        // afterwards there is no token: further 401s must not try to refresh again
        get("/api/protected").use { assertEquals(401, it.code) }
        assertEquals(1, refreshHits.get())
    }

    @Test fun `if the retried request is rejected again there is no second retry and no loop`() {
        alwaysUnauthorized = true
        get("/api/protected").use { assertEquals(401, it.code) }

        assertEquals("original + one retry only", 2, protectedHits.get())
        assertEquals(1, refreshHits.get())
    }

    @Test fun `the refresh endpoint itself is never refreshed`() {
        refreshMode = "reject"
        // refresh client has no authenticator: a 401 from /refresh-token is returned, not retried
        val bare = ApiClient.createRefreshClient(false)
        bare.newCall(Request.Builder().url(baseUrl + "api/refresh-token").post(okhttp3.RequestBody.create(null, "{}")).build())
            .execute().use { assertEquals(401, it.code) }
        assertEquals(1, refreshHits.get())
    }

    @Test fun `public endpoints never send a token and a 401 there does not trigger refresh`() {
        post("/api/login").use { assertEquals(401, it.code) }

        assertEquals(1, loginHits.get())
        assertNull("stale token must not reach login", lastLoginAuthHeader)
        assertEquals(0, refreshHits.get())
        assertNotNull("session untouched by a failed login", storage.tokens)
    }

    @Test fun `unreachable refresh endpoint raises an IOException and keeps the session`() {
        refreshMode = "error" // backend answers 500
        try {
            get("/api/protected").close()
            fail("expected IOException")
        } catch (_: IOException) {
            // expected: shown to the pilot as a network problem
        }
        assertNotNull("pilot is not logged out by a server hiccup", storage.tokens)
        assertEquals(0, expiredEvents.get())
    }

    @Test fun `without any stored token nothing is refreshed`() {
        storage.clear()
        get("/api/protected").use { assertEquals(401, it.code) }
        assertEquals(0, refreshHits.get())
    }
}
