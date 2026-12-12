package com.darhub.darhubpilot.data.auth

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/**
 * App-wide signal that the login session is over (the refresh token was rejected or expired).
 * The network layer raises it; the UI listens and sends the pilot to the login screen.
 * Screens that were not listening at that moment still recover: the tokens are already cleared,
 * so the next screen/launch finds no session and shows login.
 */
object SessionEvents {
    private val _expired = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val expired: SharedFlow<Unit> = _expired

    fun notifySessionExpired() {
        _expired.tryEmit(Unit)
    }
}
