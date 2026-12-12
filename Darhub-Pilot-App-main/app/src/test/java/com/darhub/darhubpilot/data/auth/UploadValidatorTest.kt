package com.darhub.darhubpilot.data.auth

import com.darhub.darhubpilot.data.auth.UploadValidator.Check
import org.junit.Assert.assertEquals
import org.junit.Test

class UploadValidatorTest {
    @Test fun `jpeg and png under 5 MB are accepted`() {
        assertEquals(Check.Ok, UploadValidator.check("image/jpeg", 1000))
        assertEquals(Check.Ok, UploadValidator.check("image/png", UploadValidator.MAX_BYTES))
    }
    @Test fun `webp, heic, pdf are rejected because the backend would reject them`() {
        assertEquals(Check.UnsupportedType, UploadValidator.check("image/webp", 1000))
        assertEquals(Check.UnsupportedType, UploadValidator.check("image/heic", 1000))
        assertEquals(Check.UnsupportedType, UploadValidator.check("application/pdf", 1000))
    }
    @Test fun `over 5 MB is rejected`() = assertEquals(Check.TooLarge, UploadValidator.check("image/png", UploadValidator.MAX_BYTES + 1))
    @Test fun `unknown type or size is unreadable`() {
        assertEquals(Check.Unreadable, UploadValidator.check(null, 10))
        assertEquals(Check.Unreadable, UploadValidator.check("image/png", null))
    }
}
