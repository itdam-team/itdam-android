package com.itdam.app.data.remote

import com.itdam.app.core.auth.DeviceIdStore
import com.itdam.app.core.auth.TokenStore
import com.itdam.app.core.config.serverPlatformName
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.safeApiCall
import com.itdam.app.domain.repository.PushTokenRepository
import io.ktor.client.HttpClient
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** 서버에 푸시 토큰 등록, 로그아웃하면 서버가 지우도록 로그인할 때와 같은 기기 식별값을 보냄 */
internal class RemotePushTokenRepository(
    private val client: HttpClient,
    private val tokenStore: TokenStore,
    private val deviceIdStore: DeviceIdStore,
) : PushTokenRepository {
    private val registerMutex = Mutex()

    /**
     * 앞 등록 요청이 끝난 뒤에 다음 토큰을 보냄
     * 요청 도중 취소하면 서버가 앞 요청을 나중에 처리해 옛 토큰이 남을 수 있어, 보낸 요청은 취소돼도 끝까지 기다림
     */
    override suspend fun registerPushToken(token: String): ApiResult<Unit> =
        registerMutex.withLock {
            withContext(NonCancellable) { sendPushToken(token) }
        }

    private suspend fun sendPushToken(token: String): ApiResult<Unit> {
        if (tokenStore.load() == null) return ApiResult.Success(Unit)
        return safeApiCall<Unit> {
            val request = PushTokenRequest(deviceId = deviceIdStore.getOrCreate(), platform = serverPlatformName, token = token)
            client.put(PUSH_TOKENS_PATH) { setBody(request) }
        }
    }

    private companion object {
        const val PUSH_TOKENS_PATH = "push-tokens"
    }
}

@Serializable
internal data class PushTokenRequest(
    @SerialName("device_id") val deviceId: String,
    val platform: String,
    val token: String,
)
