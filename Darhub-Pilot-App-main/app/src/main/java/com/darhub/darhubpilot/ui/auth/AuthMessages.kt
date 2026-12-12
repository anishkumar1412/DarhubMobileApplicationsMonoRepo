package com.darhub.darhubpilot.ui.auth

import android.content.Context
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.auth.AuthError
import com.darhub.darhubpilot.data.auth.AuthErrorKind

/**
 * Turns an [AuthError] into a message for the pilot.
 * For validation/duplicate errors the backend's own sentence is used when it sent one
 * ("Mobile number must be exactly 10 digits"), since it is specific and readable.
 */
fun AuthError.toUserMessage(context: Context): String = when (kind) {
    AuthErrorKind.InvalidCredentials -> context.getString(R.string.auth_err_invalid_credentials)
    AuthErrorKind.AccountNotFound -> context.getString(R.string.auth_err_account_not_found)
    AuthErrorKind.Validation -> serverMessage ?: context.getString(R.string.auth_err_validation)
    AuthErrorKind.Conflict -> serverMessage ?: context.getString(R.string.auth_err_conflict)
    AuthErrorKind.Forbidden -> serverMessage ?: context.getString(R.string.auth_err_forbidden)
    AuthErrorKind.NotFound -> serverMessage ?: context.getString(R.string.auth_err_not_found)
    AuthErrorKind.TooManyRequests -> serverMessage ?: context.getString(R.string.auth_err_too_many)
    AuthErrorKind.Server -> context.getString(R.string.auth_err_server)
    AuthErrorKind.Network -> context.getString(R.string.auth_err_network)
    AuthErrorKind.ServerUnreachable -> context.getString(R.string.auth_err_server_unreachable)
    AuthErrorKind.Timeout -> context.getString(R.string.auth_err_timeout)
    AuthErrorKind.SessionExpired -> context.getString(R.string.auth_err_session_expired)
    AuthErrorKind.NotAPilot -> context.getString(R.string.auth_err_not_pilot)
    AuthErrorKind.PostRegistrationLogin -> context.getString(R.string.auth_err_post_registration)
    AuthErrorKind.Unknown -> context.getString(R.string.auth_err_unknown)
}
