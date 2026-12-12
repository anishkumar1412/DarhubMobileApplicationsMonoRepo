package com.darhub.darhubpilot.data.auth

import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class TokenManagerTest {

    private class FakeRefresher(var result: RefreshApiResult) : TokenRefresher {
        val calls = AtomicInteger()
        val seenRefreshTokens = java.util.Collections.synchronizedList(mutableListOf<String>())
        var delayMs = 0L
        override fun refresh(refreshToken: String): RefreshApiResult {
            calls.incrementAndGet(); seenRefreshTokens += refreshToken
            if (delayMs > 0) Thread.sleep(delayMs)
            return result
        }
    }

    private fun manager(
        storage: InMemoryTokenStorage,
        refresher: FakeRefresher,
        onExpired: () -> Unit = {}
    ) = TokenManager(storage, refresher, onExpired)

    private val rejected get() = FakeRefresher(RefreshApiResult.Rejected)

    @Test fun `save, read and clear tokens`() {
        val tm = manager(InMemoryTokenStorage(), rejected)
        assertNull(tm.getAccessToken()); assertNull(tm.getRefreshToken()); assertFalse(tm.hasStoredSession())
        tm.saveTokens("a", "r")
        assertEquals("a", tm.getAccessToken()); assertEquals("r", tm.getRefreshToken()); assertTrue(tm.hasStoredSession())
        tm.clearTokens()
        assertNull(tm.getAccessToken()); assertNull(tm.getRefreshToken()); assertFalse(tm.hasStoredSession())
    }

    @Test fun `hasValidSession needs a refresh token that has not expired`() {
        assertFalse(manager(InMemoryTokenStorage(), rejected).hasValidSession())
        assertTrue(manager(InMemoryTokenStorage(StoredTokens(expiredJwt(), validJwt())), rejected).hasValidSession())   // access expired but refresh ok
        assertFalse(manager(InMemoryTokenStorage(StoredTokens(validJwt(), expiredJwt())), rejected).hasValidSession())  // refresh expired
    }

    @Test fun `hasValidAccessToken follows the access token expiry`() {
        assertTrue(manager(InMemoryTokenStorage(StoredTokens(validJwt(), validJwt())), rejected).hasValidAccessToken())
        assertFalse(manager(InMemoryTokenStorage(StoredTokens(expiredJwt(), validJwt())), rejected).hasValidAccessToken())
    }

    @Test fun `successful refresh stores BOTH rotated tokens`() {
        val storage = InMemoryTokenStorage(StoredTokens("old-access", validJwt("r1")))
        val refresher = FakeRefresher(RefreshApiResult.Success("new-access", "new-refresh"))
        val tm = manager(storage, refresher)

        val outcome = tm.refreshAccessToken("old-access")

        assertEquals(RefreshOutcome.Refreshed("new-access"), outcome)
        assertEquals(StoredTokens("new-access", "new-refresh"), storage.tokens)
    }

    @Test fun `rejected refresh clears the session and notifies once`() {
        val storage = InMemoryTokenStorage(StoredTokens("a", validJwt()))
        val expired = AtomicInteger()
        val tm = manager(storage, rejected) { expired.incrementAndGet() }

        assertEquals(RefreshOutcome.SessionExpired, tm.refreshAccessToken("a"))
        assertNull(storage.tokens)
        assertEquals(1, expired.get())
    }

    @Test fun `transient failure keeps the session`() {
        val storage = InMemoryTokenStorage(StoredTokens("a", validJwt()))
        val expired = AtomicInteger()
        val tm = manager(storage, FakeRefresher(RefreshApiResult.TransientFailure)) { expired.incrementAndGet() }

        assertEquals(RefreshOutcome.TransientFailure, tm.refreshAccessToken("a"))
        assertNotNull(storage.tokens)
        assertEquals(0, expired.get())
    }

    @Test fun `expired refresh token ends the session without calling the backend`() {
        val storage = InMemoryTokenStorage(StoredTokens("a", expiredJwt()))
        val refresher = FakeRefresher(RefreshApiResult.Success("x", "y"))
        val tm = manager(storage, refresher)

        assertEquals(RefreshOutcome.SessionExpired, tm.refreshAccessToken("a"))
        assertEquals(0, refresher.calls.get())
        assertNull(storage.tokens)
    }

    @Test fun `no stored tokens means NoSession`() {
        assertEquals(RefreshOutcome.NoSession, manager(InMemoryTokenStorage(), rejected).refreshAccessToken("a"))
    }

    @Test fun `if another caller already refreshed, reuse that token without a network call`() {
        val storage = InMemoryTokenStorage(StoredTokens("already-new", validJwt()))
        val refresher = FakeRefresher(RefreshApiResult.Success("x", "y"))
        val tm = manager(storage, refresher)

        assertEquals(RefreshOutcome.Refreshed("already-new"), tm.refreshAccessToken(failedAccessToken = "stale"))
        assertEquals(0, refresher.calls.get())
    }

    @Test fun `passing null forces a refresh even if the stored token differs`() {
        val storage = InMemoryTokenStorage(StoredTokens("a", validJwt()))
        val refresher = FakeRefresher(RefreshApiResult.Success("n", "m"))
        manager(storage, refresher).refreshAccessToken(null)
        assertEquals(1, refresher.calls.get())
    }

    @Test fun `many threads hitting 401 at once cause exactly one refresh`() {
        val storage = InMemoryTokenStorage(StoredTokens("stale", validJwt("r0")))
        val refresher = FakeRefresher(RefreshApiResult.Success("fresh", "fresh-refresh")).apply { delayMs = 150 }
        val tm = manager(storage, refresher)

        val threads = 12
        val start = CountDownLatch(1)
        val pool = Executors.newFixedThreadPool(threads)
        val results = (1..threads).map {
            pool.submit<RefreshOutcome> { start.await(); tm.refreshAccessToken("stale") }
        }
        start.countDown()
        val outcomes = results.map { it.get(10, TimeUnit.SECONDS) }
        pool.shutdown()

        assertEquals("only one backend refresh call", 1, refresher.calls.get())
        assertTrue(outcomes.all { it == RefreshOutcome.Refreshed("fresh") })
    }
}
