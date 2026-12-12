package com.darhub.darhubfarmer

import com.darhub.darhubfarmer.data.auth.JwtUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class JwtUtilsTest {

    private fun token(expSeconds: Long?): String {
        val enc = Base64.getUrlEncoder().withoutPadding()
        val payload = if (expSeconds == null) """{"id":1}""" else """{"id":1,"exp":$expSeconds}"""
        return "${enc.encodeToString("""{"alg":"HS256"}""".toByteArray())}.${enc.encodeToString(payload.toByteArray())}.sig"
    }

    @Test fun readsExpiryInMillis() = assertEquals(2_000_000_000_000L, JwtUtils.expiresAtMillis(token(2_000_000_000)))

    @Test fun futureTokenIsNotExpired() = assertFalse(JwtUtils.isExpired(token(2_000_000_000), 1_000_000_000_000L))

    @Test fun pastTokenIsExpired() = assertTrue(JwtUtils.isExpired(token(1_000_000_000), 1_500_000_000_000L))

    @Test fun tokenAboutToExpireCountsAsExpired() =
        assertTrue(JwtUtils.isExpired(token(1_000_000_010), 1_000_000_000_000L)) // 10s left < 30s skew

    @Test fun garbageIsExpiredAndHasNoExpiry() {
        assertNull(JwtUtils.expiresAtMillis("not-a-jwt"))
        assertTrue(JwtUtils.isExpired("not-a-jwt", 0))
        assertTrue(JwtUtils.isExpired(null, 0))
        assertTrue(JwtUtils.isExpired(token(null), 0))
    }
}
