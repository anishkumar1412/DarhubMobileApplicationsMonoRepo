package com.darhub.darhubfarmer.data.auth

import com.darhub.darhubfarmer.utils.NetworkMonitor
import java.io.InterruptedIOException

/**
 * Why a request never got an answer, so the farmer is told the truth instead of one generic message:
 *  - [OFFLINE]: the phone has no internet connection;
 *  - [TIMEOUT]: the phone is online and reached the server, which did not answer in time (a sleeping server
 *    waking up after being idle takes up to a minute);
 *  - [UNREACHABLE]: online, but the server could not be reached at all (DNS, refused, TLS, server down).
 */
enum class NetworkProblem {
    OFFLINE, TIMEOUT, UNREACHABLE;

    companion object {
        fun from(error: Throwable): NetworkProblem = when {
            !NetworkMonitor.isOnline() -> OFFLINE
            error is InterruptedIOException -> TIMEOUT     // SocketTimeoutException is one of these
            else -> UNREACHABLE
        }
    }
}
