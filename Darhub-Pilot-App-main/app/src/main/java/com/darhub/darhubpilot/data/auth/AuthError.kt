package com.darhub.darhubpilot.data.auth

import com.google.gson.JsonParseException
import com.google.gson.JsonParser
import java.io.IOException
import java.net.SocketTimeoutException

enum class AuthErrorKind {
    InvalidCredentials,   // login: wrong password
    AccountNotFound,      // login: no such user
    Validation,           // 400 / 422: the backend rejected the input (message is user-readable)
    Conflict,             // 409 or "already exists": duplicate e-mail / mobile
    Forbidden,            // 403
    NotFound,             // 404 outside login
    TooManyRequests,      // 429
    Server,               // 5xx
    Network,              // the device has no internet connection
    ServerUnreachable,    // the device is online but the Darhub server cannot be reached (down, refused, DNS, TLS)
    Timeout,
    SessionExpired,       // 401 on an authenticated call that refresh could not fix
    NotAPilot,            // valid login, but the account is not a pilot account
    PostRegistrationLogin,// account was created but the automatic sign-in failed
    Unknown
}

/**
 * An auth failure: what kind it is (the UI picks a friendly message from that) plus the
 * backend's own message, when it sent one, and the HTTP code for developers.
 * The message comes from the backend's `error`/`message` field and never contains tokens or credentials.
 */
data class AuthError(
    val kind: AuthErrorKind,
    val serverMessage: String? = null,
    val httpCode: Int? = null,
    /** The backend's machine-readable reason (e.g. OTP_COOLDOWN, OTP_BLOCKED, OTP_EXPIRED), when it sent one. */
    val code: String? = null,
    /** How long until the same request is allowed again (OTP cooldown / limits), when the backend said. */
    val retryAfterSeconds: Int? = null
)

sealed class AuthResult<out T> {
    data class Success<T>(val value: T) : AuthResult<T>()
    data class Failure(val error: AuthError) : AuthResult<Nothing>()
}

/** Which call failed: the same HTTP code means different things for login vs. other endpoints. */
enum class AuthOperation { Login, Register, Otp, Profile, Work }

object AuthErrorMapper {

    fun fromHttp(code: Int, body: String?, operation: AuthOperation): AuthError {
        val message = extractMessage(body)
        val kind = when (code) {
            400, 422 -> if (message?.contains("already exists", ignoreCase = true) == true) AuthErrorKind.Conflict
                        else AuthErrorKind.Validation
            401 -> if (operation == AuthOperation.Login) AuthErrorKind.InvalidCredentials else AuthErrorKind.SessionExpired
            403 -> AuthErrorKind.Forbidden
            404 -> if (operation == AuthOperation.Login) AuthErrorKind.AccountNotFound else AuthErrorKind.NotFound
            409 -> AuthErrorKind.Conflict
            429 -> AuthErrorKind.TooManyRequests
            in 500..599 -> AuthErrorKind.Server
            else -> AuthErrorKind.Unknown
        }
        return AuthError(
            kind, message, httpCode = code,
            code = extractString(body, "code"),
            retryAfterSeconds = extractInt(body, "retry_after_seconds")
        )
    }

    /**
     * @param deviceOnline whether Android reports an internet connection ([com.darhub.darhubpilot.utils.NetworkMonitor]).
     *   It decides what a failed connection means: offline -> [AuthErrorKind.Network] ("check your internet"),
     *   online -> [AuthErrorKind.ServerUnreachable] ("unable to connect to the server").
     */
    fun fromThrowable(t: Throwable, deviceOnline: Boolean = true): AuthError = when {
        !deviceOnline && t is IOException -> AuthError(AuthErrorKind.Network)
        t is SocketTimeoutException -> AuthError(AuthErrorKind.Timeout)
        // refused, no route, DNS failure, TLS failure, connection reset: the server did not answer
        t is IOException -> AuthError(AuthErrorKind.ServerUnreachable)
        // something answered, but not with JSON we understand (a proxy's HTML error page, for example)
        t is JsonParseException -> AuthError(AuthErrorKind.Server)
        else -> AuthError(AuthErrorKind.Unknown)
    }

    fun extractString(body: String?, key: String): String? = runCatching {
        JsonParser.parseString(body).asJsonObject.get(key)?.takeIf { it.isJsonPrimitive }?.asString
    }.getOrNull()

    fun extractInt(body: String?, key: String): Int? = runCatching {
        JsonParser.parseString(body).asJsonObject.get(key)?.takeIf { it.isJsonPrimitive }?.asInt
    }.getOrNull()

    /** The backend answers errors as {"error": "..."} or {"message": "..."}. */
    fun extractMessage(body: String?): String? {
        if (body.isNullOrBlank()) return null
        return try {
            val obj = JsonParser.parseString(body).asJsonObject
            listOf("error", "message")
                .mapNotNull { key -> obj.get(key)?.takeIf { it.isJsonPrimitive }?.asString }
                .firstOrNull { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }
}
