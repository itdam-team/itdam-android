package com.itdam.app.core.network

import com.itdam.app.core.auth.AuthTokenProvider
import com.itdam.app.core.config.AppConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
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
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

private const val CONNECT_TIMEOUT_MS = 10_000L
private const val REQUEST_TIMEOUT_MS = 30_000L
private const val SOCKET_TIMEOUT_MS = 30_000L

/** 플랫폼별 HTTP 엔진, Android는 OkHttp, iOS는 Darwin */
public expect fun createPlatformHttpEngine(): HttpClientEngine

/**
 * 앱 공통 HttpClient
 *
 * - 2xx가 아닌 응답도 예외로 던지지 않음, 상태 처리는 safeApiCall 담당
 * - 로그는 [AppConfig.enableNetworkLog]가 켜졌을 때만, URL과 헤더까지만 기록
 *   요청·응답 본문에는 건강정보가 들어가므로 LogLevel.BODY / ALL로 올리면 안 됨
 */
public fun createHttpClient(
    engine: HttpClientEngine,
    config: AppConfig,
    json: Json = AppJson,
    authTokenProvider: AuthTokenProvider? = null,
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

        if (authTokenProvider != null) {
            install(Auth) {
                // TODO(auth): 토큰 방식은 백엔드 답 대기 중, Bearer가 아니면 이 블록 교체
                bearer {
                    loadTokens {
                        authTokenProvider.accessToken()?.let { BearerTokens(it, null) }
                    }
                    refreshTokens {
                        // TODO(auth): 401을 받았을 때 토큰 재발급을 하는 자리
                        //  재발급 API가 정해지면 authTokenProvider.refreshAccessToken()으로 새 토큰을 받고,
                        //  실패하면 TokenStore를 비운 뒤 로그인 화면(01-01)으로 이동
                        authTokenProvider.refreshAccessToken()?.let { BearerTokens(it, null) }
                    }
                }
            }
        }
    }
