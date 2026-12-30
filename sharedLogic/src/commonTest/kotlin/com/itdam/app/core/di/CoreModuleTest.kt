package com.itdam.app.core.di

import com.itdam.app.core.auth.InMemorySecureStorage
import com.itdam.app.core.auth.SecureStorage
import com.itdam.app.core.config.AppConfig
import com.itdam.app.core.time.TimeProvider
import io.ktor.client.HttpClient
import kotlinx.serialization.json.Json
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class CoreModuleTest {
    @Test
    fun coreModuleResolvesAllDefinitions() {
        val config = AppConfig(baseUrl = "https://example.invalid/", useMock = true)
        // 테스트에는 기기의 암호화 저장소가 없어 메모리 저장소로 바꿈
        val storage = module { single<SecureStorage> { InMemorySecureStorage() } }
        val koin = koinApplication { modules(coreModule(config), storage) }.koin

        assertEquals(config, koin.get<AppConfig>())
        assertNotNull(koin.get<Json>())
        assertNotNull(koin.get<TimeProvider>())
        assertNotNull(koin.get<HttpClient>())

        koin.close()
    }
}
