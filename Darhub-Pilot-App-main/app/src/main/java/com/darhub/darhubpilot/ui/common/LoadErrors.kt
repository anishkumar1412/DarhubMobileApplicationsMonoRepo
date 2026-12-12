package com.darhub.darhubpilot.ui.common

import android.os.SystemClock
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.darhub.darhubpilot.data.auth.AuthResult
import com.darhub.darhubpilot.ui.auth.toUserMessage

/**
 * Tells the pilot when a screen could not load its data ("Unable to connect to the server", "No internet
 * connection", ...). Several screens refresh at once (each Orders tab, Home, Dashboard), so the same failure
 * would otherwise be toasted again and again: an identical message is shown only once every few seconds.
 */
private var lastMessage: String? = null
private var lastShownAt = 0L
private const val REPEAT_AFTER_MS = 6_000L

fun Fragment.reportLoadFailure(result: AuthResult<*>) {
    if (result !is AuthResult.Failure) return
    val context = context ?: return
    val message = result.error.toUserMessage(context)

    val now = SystemClock.elapsedRealtime()
    if (message == lastMessage && now - lastShownAt < REPEAT_AFTER_MS) return
    lastMessage = message
    lastShownAt = now

    Toast.makeText(context.applicationContext, message, Toast.LENGTH_LONG).show()
}
