package com.itdam.app.data.remote

import com.itdam.app.core.auth.AuthTokens
import com.itdam.app.core.auth.DeviceIdStore
import com.itdam.app.core.auth.InMemorySecureStorage
import com.itdam.app.core.auth.SecureTokenStore
import com.itdam.app.core.config.AppConfig
import com.itdam.app.core.network.AppJson
import com.itdam.app.core.network.createHttpClient
import com.itdam.app.core.result.ApiResult
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** 응답을 붙잡아 두고 푸시 토큰이 하나씩 순서대로 나가는지 확인 */
@OptIn(ExperimentalCoroutinesApi::class)
class RemotePushTokenRepositoryOrderTest {
    private val testScope = TestScope(StandardTestDispatcher())
    private val storage = InMemorySecureStorage()
    private val tokenStore = SecureTokenStore(storage, AppJson)

    /** 서버에 닿은 순서대로 담은 토큰과, 완료하면 그 상태로 응답하는 값 */
    private val sentTokens = mutableListOf<String>()
    private val responses = mutableListOf<CompletableDeferred<HttpStatusCode>>()
    private val engine =
        MockEngine(
            MockEngineConfig().apply {
                dispatcher = StandardTestDispatcher(testScope.testScheduler)
                addHandler { request ->
                    val body = AppJson.parseToJsonElement(request.body.toByteArray().decodeToString()).jsonObject
                    sentTokens += body.getValue("token").jsonPrimitive.content
                    respond("", CompletableDeferred<HttpStatusCode>().also(responses::add).await())
                }
            },
        )
    private val repository =
        RemotePushTokenRepository(
            client = createHttpClient(engine = engine, config = AppConfig(baseUrl = "https://example.invalid/", useMock = false)),
            tokenStore = tokenStore,
            deviceIdStore = DeviceIdStore(storage),
        )

    private suspend fun login() = tokenStore.save(AuthTokens(accessToken = "access-1", refreshToken = "refresh-1"))

    @Test
    fun cancelledRegister_finishesBeforeNextTokenIsSent() =
        testScope.runTest {
            login()
            val old = async { repository.registerPushToken("push-old") }
            runCurrent()
            old.cancel()
            val new = async { repository.registerPushToken("push-new") }
            runCurrent()
            assertEquals(listOf("push-old"), sentTokens)

            responses[0].complete(HttpStatusCode.NoContent)
            runCurrent()
            assertEquals(listOf("push-old", "push-new"), sentTokens)

            responses[1].complete(HttpStatusCode.NoContent)
            assertEquals(ApiResult.Success(Unit), new.await())
        }

    @Test
    fun cancelledWhileWaiting_sendsOnlyLastToken() =
        testScope.runTest {
            login()
            val first = async { repository.registerPushToken("push-1") }
            runCurrent()
            val waiting = async { repository.registerPushToken("push-2") }
            runCurrent()
            waiting.cancel()
            val last = async { repository.registerPushToken("push-3") }

            responses[0].complete(HttpStatusCode.NoContent)
            runCurrent()
            responses[1].complete(HttpStatusCode.NoContent)

            assertEquals(ApiResult.Success(Unit), first.await())
            assertEquals(ApiResult.Success(Unit), last.await())
            assertEquals(listOf("push-1", "push-3"), sentTokens)
        }

    @Test
    fun failedRegister_doesNotBlockNextToken() =
        testScope.runTest {
            login()
            val first = async { repository.registerPushToken("push-1") }
            val second = async { repository.registerPushToken("push-2") }
            runCurrent()

            responses[0].complete(HttpStatusCode.InternalServerError)
            assertIs<ApiResult.ServerError>(first.await())
            runCurrent()

            responses[1].complete(HttpStatusCode.NoContent)
            assertEquals(ApiResult.Success(Unit), second.await())
            assertEquals(listOf("push-1", "push-2"), sentTokens)
        }
}
