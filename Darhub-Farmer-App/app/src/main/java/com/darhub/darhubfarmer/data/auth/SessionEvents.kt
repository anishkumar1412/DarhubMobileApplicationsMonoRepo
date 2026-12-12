package com.darhub.darhubfarmer.data.auth

import com.darhub.darhubfarmer.utils.NetworkMonitor
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/**
 * App-wide signals raised by the network layer and handled once, centrally, in [com.darhub.darhubfarmer.App]:
 *  - [expired]: the refresh token was rejected, so the login session is over;
 *  - [unreachable]: a request could not reach the server at all (offline, wrong address, server down).
 */
object SessionEvents {
    private val _expired = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val expired: SharedFlow<Unit> = _expired

    private val _unreachable = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val unreachable: SharedFlow<Unit> = _unreachable

    fun notifySessionExpired() { _expired.tryEmit(Unit) }
    /**
     * What went wrong the last time a request could not reach the server. The screens that show their own dialog
     * (login, sign-up) only learn that "the request failed", so they read the reason from here.
     */
    @Volatile var lastProblem: NetworkProblem? = null
        private set

    fun notifyServerUnreachable(problem: NetworkProblem = NetworkProblem.UNREACHABLE) {
        lastProblem = problem
        _unreachable.tryEmit(Unit)
    }

    /** The reason for the failure being shown now; read once. Falls back to the phone's connection state. */
    fun takeLastProblem(): NetworkProblem {
        val problem = lastProblem ?: if (NetworkMonitor.isOnline()) NetworkProblem.UNREACHABLE else NetworkProblem.OFFLINE
        lastProblem = null
        return problem
    }
}
