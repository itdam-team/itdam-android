package com.itdam.app.core.result

import com.itdam.app.core.config.AppConfig
import com.itdam.app.core.error.ApiError
import com.itdam.app.core.error.FieldError
import com.itdam.app.core.network.createHttpClient
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class SafeApiCallTest {
    @Serializable
    private data class Sample(
        val id: Int,
        val name: String,
    )

    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

    private fun client(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData): HttpClient =
        createHttpClient(
            engine = MockEngine(handler),
            config = AppConfig(baseUrl = "https://example.invalid/", useMock = false),
        )

    @Test
    fun success_returnsParsedBody() =
        runTest {
            val client = client { respond("""{"id":1,"name":"가상","extra":true}""", HttpStatusCode.OK, jsonHeaders) }

            val result = safeApiCall<Sample> { client.get("sample") }

            assertEquals(ApiResult.Success(Sample(1, "가상")), result)
        }

    @Test
    fun success_unitDoesNotReadBody() =
        runTest {
            val client = client { respond("", HttpStatusCode.NoContent) }

            val result = safeApiCall<Unit> { client.get("sample") }

            assertEquals(ApiResult.Success(Unit), result)
        }

    @Test
    fun errorStatus_returnsServerErrorWithParsedApiError() =
        runTest {
            val client =
                client {
                    respond(
                        """{"code":"VALIDATION_FAILED","message":"확인 필요","details":[{"field":"name","reason":"필수"}]}""",
                        HttpStatusCode.BadRequest,
                        jsonHeaders,
                    )
                }

            val result = safeApiCall<Sample> { client.get("sample") }

            assertEquals(
                ApiResult.ServerError(
                    error = ApiError("VALIDATION_FAILED", "확인 필요", listOf(FieldError("name", "필수"))),
                    httpStatus = 400,
                ),
                result,
            )
        }

    @Test
    fun unauthorized_returnsServerError401() =
        runTest {
            val client =
                client {
                    respond("""{"code":"UNAUTHORIZED","message":"로그인이 필요해요"}""", HttpStatusCode.Unauthorized, jsonHeaders)
                }

            val result = safeApiCall<Sample> { client.get("sample") }

            val error = assertIs<ApiResult.ServerError>(result)
            assertEquals(401, error.httpStatus)
            assertEquals("UNAUTHORIZED", error.error.code)
        }

    @Test
    fun errorStatus_withNonJsonBody_usesFallbackCode() =
        runTest {
            val client = client { respond("<html>Bad Gateway</html>", HttpStatusCode.BadGateway) }

            val result = safeApiCall<Sample> { client.get("sample") }

            assertEquals(ApiResult.ServerError(ApiError("HTTP_502", ""), 502), result)
        }

    @Test
    fun ioException_returnsNetworkError() =
        runTest {
            val client = client { throw IOException("연결 실패") }

            val result = safeApiCall<Sample> { client.get("sample") }

            assertIs<ApiResult.NetworkError>(result)
        }

    @Test
    fun malformedSuccessBody_returnsUnknownError() =
        runTest {
            val client = client { respond("""{"id":"숫자 아님"}""", HttpStatusCode.OK, jsonHeaders) }

            val result = safeApiCall<Sample> { client.get("sample") }

            assertIs<ApiResult.UnknownError>(result)
        }

    @Test
    fun otherException_returnsUnknownError() =
        runTest {
            val result = safeApiCall<Sample> { throw IllegalStateException("예상 못 한 오류") }

            assertIs<ApiResult.UnknownError>(result)
        }

    @Test
    fun cancellation_isRethrown() =
        runTest {
            assertFailsWith<CancellationException> {
                safeApiCall<Sample> { throw CancellationException("취소") }
            }
        }
}
