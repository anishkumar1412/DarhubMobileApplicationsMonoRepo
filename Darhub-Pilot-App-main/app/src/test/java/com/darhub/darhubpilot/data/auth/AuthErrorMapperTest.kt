package com.darhub.darhubpilot.data.auth

import com.darhub.darhubpilot.data.auth.AuthErrorKind.*
import org.junit.Assert.*
import org.junit.Test
import com.google.gson.JsonSyntaxException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLHandshakeException

class AuthErrorMapperTest {

    private fun kind(code: Int, op: AuthOperation = AuthOperation.Profile, body: String? = null) =
        AuthErrorMapper.fromHttp(code, body, op).kind

    @Test fun `400 and 422 are validation errors`() {
        assertEquals(Validation, kind(400)); assertEquals(Validation, kind(422))
    }

    @Test fun `duplicate account messages are conflicts, even on 400`() {
        assertEquals(Conflict, kind(400, body = """{"error":"User already exists with this mobile number"}"""))
        assertEquals(Conflict, kind(409))
    }

    @Test fun `401 depends on the operation`() {
        assertEquals(InvalidCredentials, kind(401, AuthOperation.Login))
        assertEquals(SessionExpired, kind(401, AuthOperation.Profile))
    }

    @Test fun `404 depends on the operation`() {
        assertEquals(AccountNotFound, kind(404, AuthOperation.Login))
        assertEquals(NotFound, kind(404, AuthOperation.Profile))
    }

    @Test fun `403, 429 and 5xx`() {
        assertEquals(Forbidden, kind(403)); assertEquals(TooManyRequests, kind(429))
        assertEquals(Server, kind(500)); assertEquals(Server, kind(503))
    }

    @Test fun `a timeout is a timeout whether or not the phone is online`() {
        assertEquals(Timeout, AuthErrorMapper.fromThrowable(SocketTimeoutException()).kind)
        assertEquals(Timeout, AuthErrorMapper.fromThrowable(SocketTimeoutException(), deviceOnline = true).kind)
    }

    @Test fun `online but the server cannot be reached is ServerUnreachable`() {
        assertEquals(ServerUnreachable, AuthErrorMapper.fromThrowable(ConnectException("refused")).kind)
        assertEquals(ServerUnreachable, AuthErrorMapper.fromThrowable(UnknownHostException()).kind)
        assertEquals(ServerUnreachable, AuthErrorMapper.fromThrowable(SSLHandshakeException("bad cert")).kind)
        assertEquals(ServerUnreachable, AuthErrorMapper.fromThrowable(IOException("reset")).kind)
    }

    @Test fun `a phone with no internet gets the no-internet error for any connection failure`() {
        assertEquals(Network, AuthErrorMapper.fromThrowable(UnknownHostException(), deviceOnline = false).kind)
        assertEquals(Network, AuthErrorMapper.fromThrowable(ConnectException(), deviceOnline = false).kind)
        assertEquals(Network, AuthErrorMapper.fromThrowable(IOException(), deviceOnline = false).kind)
    }

    @Test fun `an unreadable response is a server problem, anything else is unknown`() {
        assertEquals(Server, AuthErrorMapper.fromThrowable(JsonSyntaxException("<html>502</html>")).kind)
        assertEquals(Unknown, AuthErrorMapper.fromThrowable(IllegalStateException()).kind)
    }

    @Test fun `extracts the backend message from error or message fields`() {
        assertEquals("Bad", AuthErrorMapper.extractMessage("""{"success":false,"error":"Bad"}"""))
        assertEquals("Nope", AuthErrorMapper.extractMessage("""{"success":false,"message":"Nope"}"""))
        assertNull(AuthErrorMapper.extractMessage("not json"))
        assertNull(AuthErrorMapper.extractMessage(null))
        assertNull(AuthErrorMapper.extractMessage(""))
    }

    @Test fun `http code is kept for developers`() {
        assertEquals(418, AuthErrorMapper.fromHttp(418, null, AuthOperation.Login).httpCode)
    }

    @Test fun `token holders never print token values`() {
        assertFalse(StoredTokens("secret-access", "secret-refresh").toString().contains("secret"))
    }
}
