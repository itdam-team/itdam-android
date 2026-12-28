package com.itdam.app.core.network

import com.itdam.app.core.config.AppConfig
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.safeApiCall
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import kotlinx.coroutines.runBlocking
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** 실제 통신 엔진으로 이 컴퓨터 안의 서버에 요청해 확인 */
class HttpEngineTest {
    private val server = OneConnectionServer()
    private val client =
        createHttpClient(engine = createPlatformHttpEngine(), config = AppConfig(baseUrl = server.url, useMock = false))

    @AfterTest
    fun tearDown() {
        client.close()
        server.close()
    }

    @Test
    fun postWithLostResponse_isSentOnlyOnce() =
        runBlocking {
            // 이어 쓰는 연결이 있어야 다시 보내는 경우가 생김
            assertIs<ApiResult.Success<Unit>>(safeApiCall<Unit> { client.get("bundles") })
            server.losesPostResponse = true

            assertIs<ApiResult.NetworkError>(safeApiCall<Unit> { client.post("bundles") { setBody("{}") } })

            assertEquals(listOf("GET", "POST"), server.receivedMethods)
        }

    @Test
    fun postBody_isSentAsWritten() =
        runBlocking {
            assertIs<ApiResult.Success<Unit>>(safeApiCall<Unit> { client.post("bundles") { setBody("""{"name":"감기약"}""") } })

            assertEquals("""{"name":"감기약"}""", server.lastBody)
        }

    /** 연결을 이어 쓰는 작은 서버, [losesPostResponse]면 POST를 다 받은 뒤 응답 없이 연결을 끊음 */
    private class OneConnectionServer {
        private val socket = ServerSocket(0, BACKLOG, InetAddress.getLoopbackAddress())
        val url: String = "http://${socket.inetAddress.hostAddress}:${socket.localPort}/"
        val receivedMethods = CopyOnWriteArrayList<String>()

        @Volatile
        var losesPostResponse = false

        @Volatile
        var lastBody = ""

        init {
            thread(isDaemon = true) {
                while (!socket.isClosed) {
                    val connection = runCatching { socket.accept() }.getOrNull() ?: break
                    thread(isDaemon = true) { connection.use { runCatching { serve(it) } } }
                }
            }
        }

        fun close() {
            socket.close()
        }

        private fun serve(connection: Socket) {
            val input = connection.getInputStream().buffered()

            fun readLine(): String =
                buildString {
                    while (true) {
                        val byte = input.read()
                        if (byte < 0 || byte == '\n'.code) break
                        if (byte != '\r'.code) append(byte.toChar())
                    }
                }
            while (true) {
                val method = readLine().substringBefore(' ').ifEmpty { return }
                val headers = generateSequence { readLine().ifEmpty { null } }.toList()
                val length =
                    headers
                        .firstOrNull { it.startsWith(CONTENT_LENGTH, ignoreCase = true) }
                        ?.substringAfter(':')
                        ?.trim()
                        ?.toInt() ?: 0
                lastBody = input.readNBytes(length).decodeToString()
                receivedMethods += method
                if (method == "POST" && losesPostResponse) return
                connection.getOutputStream().write("HTTP/1.1 200 OK\r\nContent-Length: 0\r\n\r\n".encodeToByteArray())
            }
        }

        private companion object {
            const val BACKLOG = 10
            const val CONTENT_LENGTH = "Content-Length:"
        }
    }
}
