package com.darhub.darhubfarmer.data.network

import java.util.UUID

/** Header the backend uses to run a request at most once (a retry gets the first answer back). */
const val IDEMPOTENCY_HEADER = "Idempotency-Key"

/**
 * One Idempotency-Key per distinct request. Sending the SAME request again (Confirm tapped twice, retry after a
 * timeout or a dropped connection) reuses the key, so the server returns the booking it already made instead of
 * creating a second one. A request with different content gets a new key: the server refuses a key that is reused
 * for another body. Call [clear] once the request succeeded, so the next booking is a new one.
 */
class IdempotencyKeyHolder(private val newKey: () -> String = { UUID.randomUUID().toString() }) {
    private var request: Any? = null
    private var key: String? = null

    @Synchronized
    fun keyFor(request: Any): String {
        val current = key
        if (current != null && request == this.request) return current
        return newKey().also {
            this.request = request
            key = it
        }
    }

    @Synchronized
    fun clear() {
        request = null
        key = null
    }
}

/** The same key for the same action on the same thing, every time (e.g. cancelling booking X with reason Y). */
fun stableIdempotencyKey(vararg parts: String): String =
    UUID.nameUUIDFromBytes(parts.joinToString("|").toByteArray(Charsets.UTF_8)).toString()
