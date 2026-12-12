package com.darhub.darhubfarmer.data.auth

/**
 * Reads the `exp` claim of a JWT so the app can tell, without a network call, whether a token is still usable.
 * The signature is NOT verified here (only the server can do that); this is purely a client-side expiry hint.
 * Plain Kotlin on purpose: it has to work in JVM unit tests and on API 24 (no java.util.Base64).
 */
object JwtUtils {

    /** Expiry as epoch milliseconds, or null if the token is not a readable JWT. */
    fun expiresAtMillis(token: String?): Long? {
        val payload = token?.split('.')?.getOrNull(1) ?: return null
        val json = decodeBase64Url(payload) ?: return null
        val exp = Regex("\"exp\"\\s*:\\s*(\\d+)").find(json)?.groupValues?.get(1)?.toLongOrNull() ?: return null
        return exp * 1000
    }

    /**
     * True if the token is expired, or will be within [skewMillis]. An unreadable token counts as expired:
     * the backend always issues tokens with an `exp`, so anything else is not worth sending.
     */
    fun isExpired(token: String?, nowMillis: Long, skewMillis: Long = DEFAULT_SKEW_MILLIS): Boolean {
        val exp = expiresAtMillis(token) ?: return true
        return exp - skewMillis <= nowMillis
    }

    const val DEFAULT_SKEW_MILLIS = 30_000L

    private fun decodeBase64Url(input: String): String? {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"
        var buffer = 0
        var bits = 0
        val out = java.io.ByteArrayOutputStream()
        for (c in input) {
            if (c == '=') break
            val v = alphabet.indexOf(c)
            if (v < 0) return null
            buffer = (buffer shl 6) or v
            bits += 6
            if (bits >= 8) {
                bits -= 8
                out.write((buffer shr bits) and 0xFF)
            }
        }
        return String(out.toByteArray(), Charsets.UTF_8)
    }
}
