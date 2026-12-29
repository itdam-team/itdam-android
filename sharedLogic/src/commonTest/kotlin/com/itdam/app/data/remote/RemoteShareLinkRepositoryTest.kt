package com.itdam.app.data.remote

import com.itdam.app.core.config.AppConfig
import com.itdam.app.core.network.createHttpClient
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.domain.model.ShareLinkIssue
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** 응답을 붙잡아 두고 발급 요청이 하나씩 나가는지 확인 */
@OptIn(ExperimentalCoroutinesApi::class)
class RemoteShareLinkRepositoryTest {
    private val testScope = TestScope(StandardTestDispatcher())

    /** 서버에 닿은 발급 요청, 완료하면 그 상태로 응답 */
    private val requests = mutableListOf<CompletableDeferred<HttpStatusCode>>()
    private val engine =
        MockEngine(
            MockEngineConfig().apply {
                dispatcher = testScope.testScheduler.let(::StandardTestDispatcher)
                addHandler {
                    val number = requests.size + 1
                    val status = CompletableDeferred<HttpStatusCode>().also(requests::add).await()
                    val body = if (status == HttpStatusCode.Created) link(number) else ERROR
                    respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
                }
            },
        )
    private val repository =
        RemoteShareLinkRepository(
            createHttpClient(engine = engine, config = AppConfig(baseUrl = "https://example.invalid/", useMock = false)),
        )

    @Test
    fun cancelledIssue_finishesBeforeNextRequestIsSent() =
        testScope.runTest {
            val first = async { repository.issueShareLink() }
            runCurrent()
            first.cancel()
            val second = async { repository.issueShareLink() }
            runCurrent()
            assertEquals(1, requests.size)

            requests[0].complete(HttpStatusCode.Created)
            runCurrent()
            assertTrue(first.isCancelled)
            assertEquals(2, requests.size)

            requests[1].complete(HttpStatusCode.Created)
            assertEquals(url(2), assertIs<ShareLinkIssue.Issued>(second.await().getOrNull()).link.url)
        }

    @Test
    fun cancelledIssue_dropsLateResult() =
        testScope.runTest {
            var isDelivered = false
            val issue =
                launch {
                    repository.issueShareLink()
                    isDelivered = true
                }
            runCurrent()
            issue.cancel()

            requests[0].complete(HttpStatusCode.Created)
            runCurrent()

            assertTrue(issue.isCompleted)
            assertFalse(isDelivered)
        }

    @Test
    fun cancelledWhileWaiting_sendsNoRequest() =
        testScope.runTest {
            val first = async { repository.issueShareLink() }
            runCurrent()
            val waiting = async { repository.issueShareLink() }
            runCurrent()
            waiting.cancel()
            val last = async { repository.issueShareLink() }

            requests[0].complete(HttpStatusCode.Created)
            runCurrent()
            assertEquals(2, requests.size)

            requests[1].complete(HttpStatusCode.Created)
            assertEquals(url(1), assertIs<ShareLinkIssue.Issued>(first.await().getOrNull()).link.url)
            assertEquals(url(2), assertIs<ShareLinkIssue.Issued>(last.await().getOrNull()).link.url)
            assertEquals(2, requests.size)
        }

    @Test
    fun failedIssue_doesNotBlockNextRequest() =
        testScope.runTest {
            val first = async { repository.issueShareLink() }
            val second = async { repository.issueShareLink() }
            runCurrent()

            requests[0].complete(HttpStatusCode.InternalServerError)
            assertIs<ApiResult.ServerError>(first.await())
            runCurrent()

            requests[1].complete(HttpStatusCode.Created)
            assertIs<ShareLinkIssue.Issued>(second.await().getOrNull())
        }

    private companion object {
        const val ERROR = """{"code":"INTERNAL_ERROR","message":"확인용 실패"}"""

        fun url(number: Int) = "https://example.invalid/r/token$number"

        fun link(number: Int) = """{"url":"${url(number)}","expires_at":"2026-11-22T14:10:00+09:00","ttl_minutes":10}"""
    }
}
