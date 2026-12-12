package com.darhub.darhubpilot.data.auth

import java.util.Base64

/** Builds an unsigned JWT-shaped string with the given expiry (epoch seconds). Signature is not checked client-side. */
fun fakeJwt(expEpochSeconds: Long, tag: String = "x"): String {
    fun b64(s: String) = Base64.getUrlEncoder().withoutPadding().encodeToString(s.toByteArray())
    return "${b64("""{"alg":"HS256","typ":"JWT"}""")}.${b64("""{"id":1,"tag":"$tag","exp":$expEpochSeconds}""")}.sig"
}

fun nowSeconds() = System.currentTimeMillis() / 1000
fun validJwt(tag: String = "ok") = fakeJwt(nowSeconds() + 3600, tag)
fun expiredJwt(tag: String = "old") = fakeJwt(nowSeconds() - 3600, tag)

class InMemoryTokenStorage(initial: StoredTokens? = null) : TokenStorage {
    @Volatile var tokens: StoredTokens? = initial
    override fun load() = tokens
    override fun save(tokens: StoredTokens) { this.tokens = tokens }
    override fun clear() { tokens = null }
}
