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
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** 서버에 푸시 토큰 등록, 로그아웃하면 서버가 지우도록 로그인할 때와 같은 기기 식별값을 보냄 */
internal class RemotePushTokenRepository(
    private val client: HttpClient,
    private val tokenStore: TokenStore,
    private val deviceIdStore: DeviceIdStore,
) : PushTokenRepository {
    override suspend fun registerPushToken(token: String): ApiResult<Unit> {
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
