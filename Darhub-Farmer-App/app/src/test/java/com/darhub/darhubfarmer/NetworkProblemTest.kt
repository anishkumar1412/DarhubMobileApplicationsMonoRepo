package com.darhub.darhubfarmer

import com.darhub.darhubfarmer.data.auth.NetworkProblem
import com.darhub.darhubfarmer.data.auth.SessionEvents
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import org.junit.Assert.assertEquals
import org.junit.Test

class NetworkProblemTest {

    // NetworkMonitor counts the device as online until it is initialised (as in unit tests)

    @Test fun a_slow_server_is_a_timeout() {
        assertEquals(NetworkProblem.TIMEOUT, NetworkProblem.from(SocketTimeoutException("timeout")))
    }

    @Test fun other_connection_failures_are_unreachable() {
        assertEquals(NetworkProblem.UNREACHABLE, NetworkProblem.from(ConnectException("refused")))
        assertEquals(NetworkProblem.UNREACHABLE, NetworkProblem.from(UnknownHostException("dns")))
        assertEquals(NetworkProblem.UNREACHABLE, NetworkProblem.from(IOException("reset")))
    }

    @Test fun the_reason_is_read_once() {
        SessionEvents.notifyServerUnreachable(NetworkProblem.TIMEOUT)
        assertEquals(NetworkProblem.TIMEOUT, SessionEvents.takeLastProblem())
        // consumed: the next failure without a recorded reason falls back to the connection state
        assertEquals(NetworkProblem.UNREACHABLE, SessionEvents.takeLastProblem())
    }
}
