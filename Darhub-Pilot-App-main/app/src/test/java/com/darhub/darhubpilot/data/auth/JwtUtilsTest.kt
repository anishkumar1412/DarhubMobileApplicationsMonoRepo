package com.darhub.darhubpilot.data.auth

import org.junit.Assert.*
import org.junit.Test

class JwtUtilsTest {

    @Test fun `reads exp claim in milliseconds`() {
        assertEquals(1_900_000_000_000L, JwtUtils.expiresAtMillis(fakeJwt(1_900_000_000)))
    }

    @Test fun `unreadable tokens have no expiry and count as expired`() {
        assertNull(JwtUtils.expiresAtMillis(null))
        assertNull(JwtUtils.expiresAtMillis("not-a-jwt"))
        assertNull(JwtUtils.expiresAtMillis("a.b!.c"))
        assertTrue(JwtUtils.isExpired("garbage", System.currentTimeMillis()))
        assertTrue(JwtUtils.isExpired(null, System.currentTimeMillis()))
    }

    @Test fun `future token is valid, past token is expired`() {
        val now = System.currentTimeMillis()
        assertFalse(JwtUtils.isExpired(validJwt(), now))
        assertTrue(JwtUtils.isExpired(expiredJwt(), now))
    }

    @Test fun `token about to expire counts as expired because of the safety margin`() {
        val now = System.currentTimeMillis()
        val expiresInTenSeconds = fakeJwt(now / 1000 + 10)
        assertTrue(JwtUtils.isExpired(expiresInTenSeconds, now))                     // inside the 30 s margin
        assertFalse(JwtUtils.isExpired(expiresInTenSeconds, now, skewMillis = 0))
    }
}
