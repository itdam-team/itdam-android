package com.itdam.app.core.network

import com.itdam.app.core.auth.AuthTokenProvider
import com.itdam.app.core.config.AppConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpResponseValidator
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.logging.SIMPLE
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.request
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

private const val CONNECT_TIMEOUT_MS = 10_000L
private const val REQUEST_TIMEOUT_MS = 30_000L
private const val SOCKET_TIMEOUT_MS = 30_000L

private const val BEARER_PREFIX = "Bearer "

/** 플랫폼별 HTTP 엔진, Android는 OkHttp, iOS는 Darwin */
public expect fun createPlatformHttpEngine(): HttpClientEngine

/**
 * 앱 공통 HttpClient
 *
 * - 2xx가 아닌 응답도 예외로 던지지 않음, 상태 처리는 safeApiCall 담당
 * - 로그는 [AppConfig.enableNetworkLog]가 켜졌을 때만, URL과 헤더까지만 기록
 *   요청·응답 본문에는 건강정보가 들어가므로 LogLevel.BODY / ALL로 올리면 안 됨
 * - [authTokenProvider]를 넘기면 요청마다 액세스 토큰을 붙이고, 401을 받으면 한 번만 갱신해 다시 요청
 *   넘기지 않으면 인증 헤더 없이 요청, 로그인과 토큰 갱신 전용
 * - [onErrorResponse]를 넘기면 2xx가 아닌 응답마다 본문을 전달, 요청한 쪽도 같은 응답을 그대로 받음
 */
public fun createHttpClient(
    engine: HttpClientEngine,
    config: AppConfig,
    json: Json = AppJson,
    authTokenProvider: AuthTokenProvider? = null,
    onErrorResponse: ((body: String) -> Unit)? = null,
): HttpClient =
    HttpClient(engine) {
        expectSuccess = false

        install(ContentNegotiation) {
            json(json)
        }

        install(HttpTimeout) {
            connectTimeoutMillis = CONNECT_TIMEOUT_MS
            requestTimeoutMillis = REQUEST_TIMEOUT_MS
            socketTimeoutMillis = SOCKET_TIMEOUT_MS
        }

        defaultRequest {
            if (config.baseUrl.isNotBlank()) url(config.baseUrl)
            contentType(ContentType.Application.Json)
        }

        if (config.enableNetworkLog) {
            install(Logging) {
                logger = Logger.SIMPLE
                level = LogLevel.HEADERS
                sanitizeHeader { header -> header == HttpHeaders.Authorization }
            }
        }

        if (onErrorResponse != null) {
            HttpResponseValidator {
                validateResponse { response ->
                    if (!response.status.isSuccess()) onErrorResponse(response.bodyAsText())
                }
            }
        }

        if (authTokenProvider != null) {
            install(Auth) {
                bearer {
                    // 로그아웃하거나 다른 계정으로 로그인해도 앞의 토큰이 남지 않도록 보관소에서 매번 읽음
                    cacheTokens = false
                    // 화면을 떠나 요청이 취소돼도 서버가 이미 바꾼 토큰을 잃지 않게 함
                    nonCancellableRefresh = true
                    loadTokens {
                        authTokenProvider.accessToken()?.let { BearerTokens(it, null) }
                    }
                    refreshTokens {
                        val rejected = response.request.headers[HttpHeaders.Authorization]?.removePrefix(BEARER_PREFIX)
                        authTokenProvider.refreshAccessToken(rejected)?.let { BearerTokens(it, null) }
                    }
                }
            }
        }
    }
