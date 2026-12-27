package com.itdam.app.data.remote

import com.itdam.app.core.auth.AuthTokenProvider
import com.itdam.app.core.auth.AuthTokens
import com.itdam.app.core.auth.SessionExpirationNotifier
import com.itdam.app.core.auth.TokenStore
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.safeApiCall
import io.ktor.client.HttpClient
import io.ktor.client.plugins.timeout
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * 보관한 토큰을 요청에 붙이고, 만료되면 서버에서 새 토큰을 받음
 * [client]는 인증 헤더와 갱신이 없는 HttpClient, 갱신 요청이 다시 갱신을 부르지 않게 함
 */
internal class RemoteAuthTokenProvider(
    private val client: HttpClient,
    private val tokenStore: TokenStore,
    private val expirationNotifier: SessionExpirationNotifier,
) : AuthTokenProvider {
    private val refreshMutex = Mutex()

    override suspend fun accessToken(): String? = tokenStore.load()?.accessToken

    override suspend fun refreshAccessToken(rejectedAccessToken: String?): String? =
        refreshMutex.withLock {
            val tokens = tokenStore.load() ?: return@withLock null
            // 기다리는 동안 다른 요청이 이미 갱신했으면 그 토큰을 사용
            if (tokens.accessToken != rejectedAccessToken) return@withLock tokens.accessToken
            refresh(tokens)
        }

    private suspend fun refresh(tokens: AuthTokens): String? {
        val result =
            safeApiCall<AuthTokensResponse> {
                client.post(REFRESH_PATH) {
                    timeout { requestTimeoutMillis = REFRESH_TIMEOUT_MS }
                    setBody(RefreshRequest(tokens.refreshToken))
                }
            }
        return when (result) {
            is ApiResult.Success -> {
                val refreshed = result.data.toAuthTokens()
                refreshed.accessToken.takeIf { tokenStore.replace(expected = tokens, updated = refreshed) }
            }

            is ApiResult.ServerError -> {
                if (result.httpStatus == HttpStatusCode.Unauthorized.value) expire(tokens)
                null
            }

            is ApiResult.NetworkError -> {
                throw result.cause
            }

            is ApiResult.UnknownError -> {
                null
            }
        }
    }

    // 갱신하는 사이 로그아웃했거나 다시 로그인했으면 풀린 것으로 보지 않음
    private suspend fun expire(tokens: AuthTokens) {
        if (tokenStore.replace(expected = tokens, updated = null)) expirationNotifier.notifyExpired()
    }

    private companion object {
        const val REFRESH_PATH = "auth/refresh"

        // 서버는 교체한 리프레시 토큰을 30초 동안만 다시 받음, 응답을 잃어도 그 안에 다시 시도할 수 있게 공통 제한 시간보다 짧게 둠
        const val REFRESH_TIMEOUT_MS = 10_000L
    }
}
