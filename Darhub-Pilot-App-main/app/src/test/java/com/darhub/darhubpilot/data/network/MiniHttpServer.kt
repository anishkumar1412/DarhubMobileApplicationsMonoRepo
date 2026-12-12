package com.darhub.darhubpilot.data.network

import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.Executors

/** A minimal HTTP/1.1 server for tests (one thread per connection, `Connection: close`), so no extra dependency is needed. */
class MiniHttpServer(private val handler: (Request) -> Response) {

    class Request(val method: String, val path: String, val headers: Map<String, String>) {
        fun header(name: String): String? = headers[name.lowercase()]
    }

    class Response(val code: Int, val body: String)

    private val socket = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
    private val pool = Executors.newCachedThreadPool()
    val port: Int get() = socket.localPort

    fun start() {
        pool.execute {
            while (!socket.isClosed) {
                val client = try { socket.accept() } catch (_: Exception) { return@execute }
                pool.execute { serve(client) }
            }
        }
    }

    fun stop() {
        socket.close()
        pool.shutdownNow()
    }

    private fun serve(client: Socket) = client.use {
        try {
            val input = client.getInputStream().bufferedReader(Charsets.ISO_8859_1)
            val requestLine = input.readLine() ?: return
            val (method, path) = requestLine.split(" ").let { it[0] to it[1] }
            val headers = mutableMapOf<String, String>()
            while (true) {
                val line = input.readLine() ?: break
                if (line.isEmpty()) break
                val idx = line.indexOf(':')
                if (idx > 0) headers[line.substring(0, idx).trim().lowercase()] = line.substring(idx + 1).trim()
            }
            headers["content-length"]?.toIntOrNull()?.let { len -> repeat(len) { input.read() } } // drain the body

            val response = handler(Request(method, path, headers))
            val bytes = response.body.toByteArray()
            val out = client.getOutputStream()
            out.write(
                ("HTTP/1.1 ${response.code} X\r\nContent-Type: application/json\r\n" +
                    "Content-Length: ${bytes.size}\r\nConnection: close\r\n\r\n").toByteArray()
            )
            out.write(bytes)
            out.flush()
        } catch (_: Exception) {
            // client went away; nothing to do
        }
    }
}
