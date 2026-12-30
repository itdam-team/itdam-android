package com.itdam.app.core.di

import com.itdam.app.core.auth.AuthTokenProvider
import com.itdam.app.core.auth.DeviceIdStore
import com.itdam.app.core.auth.SecureTokenStore
import com.itdam.app.core.auth.SessionExpirationNotifier
import com.itdam.app.core.auth.SignupStageMismatchNotifier
import com.itdam.app.core.auth.TokenStore
import com.itdam.app.core.config.AppConfig
import com.itdam.app.core.network.AppJson
import com.itdam.app.core.network.createHttpClient
import com.itdam.app.core.network.createPlatformHttpEngine
import com.itdam.app.core.time.SystemTimeProvider
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.data.dataModule
import com.itdam.app.data.remote.RemoteAuthTokenProvider
import com.itdam.app.data.remote.readSignupStageMismatch
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import kotlinx.serialization.json.Json
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.qualifier.Qualifier
import org.koin.core.qualifier.named
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

/** 인증 헤더와 토큰 갱신이 없는 HttpClient, 로그인과 토큰 갱신 요청 전용 */
internal val UnauthenticatedClient: Qualifier = named("unauthenticated")

/** 저장하기 전에 적던 내용의 암호화 저장소, 자주 쓰는 동안 문제가 생겨도 로그인이 풀리지 않도록 로그인 토큰과 나눔 */
internal val DraftStorage: Qualifier = named("draft")

/** 공통 계층 Koin 모듈 */
public fun coreModule(config: AppConfig): Module =
    module {
        includes(platformModule())
        single<AppConfig> { config }
        single<Json> { AppJson }
        single<TimeProvider> { SystemTimeProvider() }
        single<HttpClientEngine> { createPlatformHttpEngine() }
        single<TokenStore> { SecureTokenStore(storage = get(), json = get()) }
        single<DeviceIdStore> { DeviceIdStore(storage = get()) }
        single<HttpClient> {
            createHttpClient(
                engine = get(),
                config = get(),
                json = get(),
                authTokenProvider = get(),
                onErrorResponse = { body -> readSignupStageMismatch(body)?.let(get<SignupStageMismatchNotifier>()::notifyMismatch) },
            )
        }
        single<HttpClient>(UnauthenticatedClient) { createHttpClient(engine = get(), config = get(), json = get()) }
        single<SessionExpirationNotifier> { SessionExpirationNotifier() }
        single<SignupStageMismatchNotifier> { SignupStageMismatchNotifier() }
        single<AuthTokenProvider> {
            RemoteAuthTokenProvider(client = get(UnauthenticatedClient), tokenStore = get(), expirationNotifier = get())
        }
    }

/**
 * 플랫폼 앱 시작 시 한 번 호출, 공통 계층과 저장소([dataModule])를 함께 등록
 * Android는 [appDeclaration]에서 androidContext 등을 추가
 */
public fun initKoin(
    config: AppConfig,
    extraModules: List<Module> = emptyList(),
    appDeclaration: KoinAppDeclaration = {},
): KoinApplication =
    startKoin {
        appDeclaration()
        modules(listOf(coreModule(config), dataModule(config)) + extraModules)
    }
