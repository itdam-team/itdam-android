package com.itdam.app.core.di

import com.itdam.app.core.config.AppConfig
import com.itdam.app.core.time.TimeProvider
import io.ktor.client.HttpClient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlinx.serialization.json.Json
import org.koin.dsl.koinApplication

class CoreModuleTest {

    @Test
    fun coreModuleResolvesAllDefinitions() {
        val config = AppConfig(baseUrl = "https://example.invalid/", useMock = true)
        val koin = koinApplication { modules(coreModule(config)) }.koin

        assertEquals(config, koin.get<AppConfig>())
        assertNotNull(koin.get<Json>())
        assertNotNull(koin.get<TimeProvider>())
        assertNotNull(koin.get<HttpClient>())

        koin.close()
    }
}
