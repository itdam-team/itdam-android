package com.itdam.app.data.remote

import com.itdam.app.core.auth.AuthTokens
import com.itdam.app.core.auth.DeviceIdStore
import com.itdam.app.core.auth.InMemorySecureStorage
import com.itdam.app.core.auth.SecureTokenStore
import com.itdam.app.core.config.AppConfig
import com.itdam.app.core.config.serverPlatformName
import com.itdam.app.core.network.AppJson
import com.itdam.app.core.network.createHttpClient
import com.itdam.app.core.result.ApiResult
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.encodedPath
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RemotePushTokenRepositoryTest {
    private val storage = InMemorySecureStorage()
    private val tokenStore = SecureTokenStore(storage, AppJson)
    private val deviceIdStore = DeviceIdStore(storage)
    private val engine = MockEngine { respond("", HttpStatusCode.NoContent) }
    private val repository =
        RemotePushTokenRepository(
            client = createHttpClient(engine = engine, config = AppConfig(baseUrl = "https://example.invalid/", useMock = false)),
            tokenStore = tokenStore,
            deviceIdStore = deviceIdStore,
        )

    @Test
    fun register_sendsLoginDeviceAndPlatform() =
        runTest {
            tokenStore.save(AuthTokens(accessToken = "access-1", refreshToken = "refresh-1"))

            assertEquals(ApiResult.Success(Unit), repository.registerPushToken("push-1"))

            val request = engine.requestHistory.single()
            assertEquals(HttpMethod.Put, request.method)
            assertEquals("/push-tokens", request.url.encodedPath)
            val body = AppJson.parseToJsonElement(request.body.toByteArray().decodeToString()).jsonObject
            assertEquals(
                mapOf("device_id" to deviceIdStore.getOrCreate(), "platform" to serverPlatformName, "token" to "push-1"),
                body.mapValues { it.value.jsonPrimitive.content },
            )
            assertTrue(serverPlatformName in listOf("ANDROID", "IOS"))
        }

    @Test
    fun registerBeforeLogin_sendsNothing() =
        runTest {
            assertEquals(ApiResult.Success(Unit), repository.registerPushToken("push-1"))
            assertTrue(engine.requestHistory.isEmpty())
        }
}
