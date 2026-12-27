package com.itdam.app.data.remote

import com.itdam.app.core.auth.AuthTokens
import com.itdam.app.core.auth.InMemorySecureStorage
import com.itdam.app.core.auth.SecureTokenStore
import com.itdam.app.core.auth.SessionExpirationNotifier
import com.itdam.app.core.config.AppConfig
import com.itdam.app.core.network.AppJson
import com.itdam.app.core.network.createHttpClient
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.safeApiCall
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpTimeoutCapability
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.encodedPath
import io.ktor.http.headersOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class RemoteAuthTokenProviderTest {
    private val storage = InMemorySecureStorage()
    private val tokenStore = SecureTokenStore(storage, AppJson)
    private val notifier = SessionExpirationNotifier()

    private val expired = AuthTokens(accessToken = "access-1", refreshToken = "refresh-1")
    private val refreshed = AuthTokens(accessToken = "access-2", refreshToken = "refresh-2")

    private val requests = mutableListOf<String>()

    // 갱신 요청의 응답, 테스트마다 바꿈
    private var onRefresh: suspend MockRequestHandleScope.() -> HttpResponseData = { respondTokens() }

    private val engine =
        MockEngine { request ->
            requests += "${request.url.encodedPath} ${request.headers[HttpHeaders.Authorization]}"
            when {
                request.url.encodedPath == "/auth/refresh" -> onRefresh()
                request.headers[HttpHeaders.Authorization] == "Bearer access-2" -> respond("", HttpStatusCode.NoContent)
                else -> respondError("ACCESS_TOKEN_EXPIRED")
            }
        }

    private val client: HttpClient =
        createHttpClient(
            engine = engine,
            config = config,
            authTokenProvider =
                RemoteAuthTokenProvider(
                    client = createHttpClient(engine = engine, config = config),
                    tokenStore = tokenStore,
                    expirationNotifier = notifier,
                ),
        )

    private suspend fun request(): ApiResult<Unit> = safeApiCall { client.get("me") }

    private fun TestScope.countExpirations(): () -> Int {
        var count = 0
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { notifier.events.collect { count++ } }
        return { count }
    }

    @Test
    fun expiredToken_isRefreshedAndRequestIsRetried() =
        runTest {
            tokenStore.save(expired)

            assertEquals(ApiResult.Success(Unit), request())

            assertEquals(listOf("/me Bearer access-1", "/auth/refresh null", "/me Bearer access-2"), requests)
            assertEquals(refreshed, tokenStore.load())
            // 앱을 다시 열어도 새 토큰으로 이어짐
            assertEquals(refreshed, SecureTokenStore(storage, AppJson).load())
        }

    @Test
    fun refreshRequest_sendsStoredRefreshToken() =
        runTest {
            tokenStore.save(expired)

            request()

            val refreshRequest = engine.requestHistory.single { it.url.encodedPath == "/auth/refresh" }
            assertEquals("""{"refresh_token":"refresh-1"}""", refreshRequest.bodyText())
        }

    @Test
    fun refreshRequest_stopsWaitingWhileServerStillAcceptsOldToken() =
        runTest {
            tokenStore.save(expired)

            request()

            val refreshRequest = engine.requestHistory.single { it.url.encodedPath == "/auth/refresh" }
            assertEquals(REFRESH_TIMEOUT_MS, refreshRequest.timeoutMillis())
            val otherRequest = engine.requestHistory.first { it.url.encodedPath == "/me" }
            assertEquals(COMMON_TIMEOUT_MS, otherRequest.timeoutMillis())
        }

    @Test
    fun timeoutWhileRefreshing_keepsTokensAndNextRequestRefreshesAgain() =
        runTest {
            val expirations = countExpirations()
            tokenStore.save(expired)
            onRefresh = { throw HttpRequestTimeoutException("auth/refresh", REFRESH_TIMEOUT_MS) }
            assertIs<ApiResult.NetworkError>(request())
            assertEquals(expired, tokenStore.load())
            assertEquals(0, expirations())

            onRefresh = { respondTokens() }
            assertEquals(ApiResult.Success(Unit), request())
            assertEquals(refreshed, tokenStore.load())
        }

    @Test
    fun simultaneousExpirations_refreshOnce() =
        runTest {
            tokenStore.save(expired)
            val gate = CompletableDeferred<Unit>()
            onRefresh = {
                gate.await()
                respondTokens()
            }

            val results = List(SIMULTANEOUS_REQUESTS) { async(start = CoroutineStart.UNDISPATCHED) { request() } }
            gate.complete(Unit)

            assertEquals(List(SIMULTANEOUS_REQUESTS) { ApiResult.Success(Unit) }, results.awaitAll())
            assertEquals(1, requests.count { it.startsWith("/auth/refresh") })
        }

    @Test
    fun rejectedRefresh_removesTokensAndNotifiesOnce() =
        runTest {
            val expirations = countExpirations()
            tokenStore.save(expired)
            onRefresh = { respondError("REFRESH_TOKEN_INVALID") }

            val result = assertIs<ApiResult.ServerError>(request())
            request()

            assertEquals(401, result.httpStatus)
            assertNull(tokenStore.load())
            assertEquals(1, expirations())
        }

    @Test
    fun connectionFailureWhileRefreshing_keepsTokens() =
        runTest {
            val expirations = countExpirations()
            tokenStore.save(expired)
            onRefresh = { throw IOException("연결 실패") }

            assertIs<ApiResult.NetworkError>(request())

            assertEquals(expired, tokenStore.load())
            assertEquals(0, expirations())
        }

    @Test
    fun serverFailureWhileRefreshing_keepsTokens() =
        runTest {
            val expirations = countExpirations()
            tokenStore.save(expired)
            onRefresh = { respond("", HttpStatusCode.ServiceUnavailable) }

            assertIs<ApiResult.ServerError>(request())

            assertEquals(expired, tokenStore.load())
            assertEquals(0, expirations())
        }

    @Test
    fun logoutWhileRefreshing_staysLoggedOut() =
        runTest {
            val expirations = countExpirations()
            tokenStore.save(expired)
            onRefresh = {
                tokenStore.clear()
                respondTokens()
            }

            request()

            assertNull(tokenStore.load())
            assertEquals(0, expirations())
        }

    @Test
    fun loginWhileRefreshIsRejected_keepsNewLogin() =
        runTest {
            val expirations = countExpirations()
            val newLogin = AuthTokens(accessToken = "access-9", refreshToken = "refresh-9")
            tokenStore.save(expired)
            onRefresh = {
                tokenStore.save(newLogin)
                respondError("REFRESH_TOKEN_REUSED")
            }

            request()

            assertEquals(newLogin, tokenStore.load())
            assertEquals(0, expirations())
        }

    @Test
    fun withoutTokens_requestsWithoutHeaderAndDoesNotRefresh() =
        runTest {
            val expirations = countExpirations()

            request()

            assertEquals(listOf("/me null"), requests)
            assertEquals(0, expirations())
        }

    private fun HttpRequestData.timeoutMillis(): Long? = getCapabilityOrNull(HttpTimeoutCapability)?.requestTimeoutMillis

    private suspend fun HttpRequestData.bodyText(): String = body.toByteArray().decodeToString()

    private fun MockRequestHandleScope.respondTokens(): HttpResponseData =
        respond(
            """{"access_token":"access-2","refresh_token":"refresh-2","expires_in":3600,"refresh_expires_in":5184000,"signup_step":"DONE"}""",
            HttpStatusCode.OK,
            jsonHeaders,
        )

    private fun MockRequestHandleScope.respondError(code: String): HttpResponseData =
        respond("""{"code":"$code","message":"개발자용 설명"}""", HttpStatusCode.Unauthorized, jsonHeaders)

    private companion object {
        const val SIMULTANEOUS_REQUESTS = 3
        const val REFRESH_TIMEOUT_MS = 10_000L
        const val COMMON_TIMEOUT_MS = 30_000L
        val config = AppConfig(baseUrl = "https://example.invalid/", useMock = false)
        val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
    }
}
