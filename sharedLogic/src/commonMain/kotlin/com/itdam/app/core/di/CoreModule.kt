package com.itdam.app.core.di

import com.itdam.app.core.auth.AuthTokenProvider
import com.itdam.app.core.auth.DeviceIdStore
import com.itdam.app.core.auth.SecureTokenStore
import com.itdam.app.core.auth.TokenStore
import com.itdam.app.core.config.AppConfig
import com.itdam.app.core.network.AppJson
import com.itdam.app.core.network.createHttpClient
import com.itdam.app.core.network.createPlatformHttpEngine
import com.itdam.app.core.time.SystemTimeProvider
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.data.dataModule
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import kotlinx.serialization.json.Json
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

/**
 * 공통 계층 Koin 모듈
 *
 * TODO(auth): AuthTokenProvider는 구현이 생기면 여기에 등록, 등록 전에는 HttpClient가 인증 헤더 없이 생성
 */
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
                authTokenProvider = getOrNull<AuthTokenProvider>(),
            )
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
