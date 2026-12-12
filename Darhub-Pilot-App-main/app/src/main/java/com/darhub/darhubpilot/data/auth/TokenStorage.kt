package com.darhub.darhubpilot.data.auth

/** The access/refresh token pair. toString() is redacted so a stray log line can never leak a token. */
data class StoredTokens(val accessToken: String, val refreshToken: String) {
    override fun toString() = "StoredTokens(accessToken=***, refreshToken=***)"
}

/** Where tokens live between app launches. The real implementation encrypts them; tests use an in-memory one. */
interface TokenStorage {
    fun load(): StoredTokens?
    fun save(tokens: StoredTokens)
    fun clear()
}
