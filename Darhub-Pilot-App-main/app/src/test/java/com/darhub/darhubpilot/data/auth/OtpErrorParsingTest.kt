package com.darhub.darhubpilot.data.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** What the OTP dialog needs from a refused request: the reason and how long to wait. */
class OtpErrorParsingTest {

    @Test fun `a resend that is too early carries the code and the seconds to wait`() {
        val body = """{"success":false,"message":"Please wait 21 seconds before requesting another code.","code":"OTP_COOLDOWN","retry_after_seconds":21}"""
        val error = AuthErrorMapper.fromHttp(429, body, AuthOperation.Otp)
        assertEquals(AuthErrorKind.TooManyRequests, error.kind)
        assertEquals("OTP_COOLDOWN", error.code)
        assertEquals(21, error.retryAfterSeconds)
        assertEquals("Please wait 21 seconds before requesting another code.", error.serverMessage)
    }

    @Test fun `a block carries its own wait`() {
        val error = AuthErrorMapper.fromHttp(429, """{"message":"Too many wrong codes.","code":"OTP_BLOCKED","retry_after_seconds":900}""", AuthOperation.Otp)
        assertEquals("OTP_BLOCKED", error.code)
        assertEquals(900, error.retryAfterSeconds)
    }

    @Test fun `errors without a reason still work`() {
        val error = AuthErrorMapper.fromHttp(400, """{"message":"Incorrect email OTP. 2 attempts left."}""", AuthOperation.Otp)
        assertEquals(AuthErrorKind.Validation, error.kind)
        assertNull(error.code)
        assertNull(error.retryAfterSeconds)
        val unparsable = AuthErrorMapper.fromHttp(502, "<html>bad gateway</html>", AuthOperation.Otp)
        assertNull(unparsable.code)
    }
}
