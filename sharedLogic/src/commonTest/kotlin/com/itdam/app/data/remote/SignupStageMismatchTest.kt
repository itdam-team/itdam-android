package com.itdam.app.data.remote

import com.itdam.app.core.auth.AuthTokens
import com.itdam.app.core.auth.InMemorySecureStorage
import com.itdam.app.core.auth.SecureStorage
import com.itdam.app.core.auth.SignupStageMismatchNotifier
import com.itdam.app.core.auth.TokenStore
import com.itdam.app.core.config.AppConfig
import com.itdam.app.core.di.coreModule
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.safeApiCall
import com.itdam.app.domain.model.SignupStage
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.encodedPath
import io.ktor.http.headersOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SignupStageMismatchTest {
    @Test
    fun incompleteSignup_isReadAsRemainingStage() {
        assertEquals(SignupStage.CONSENT_PENDING, readSignupStageMismatch(incomplete("CONSENT")))
        assertEquals(SignupStage.BASIC_INFO_PENDING, readSignupStageMismatch(incomplete("PROFILE")))
        assertEquals(SignupStage.CONSENT_PENDING, readSignupStageMismatch("""{"code":"SIGNUP_STEP_MISMATCH","message":"x"}"""))
    }

    @Test
    fun otherErrors_areNotMismatch() {
        val bodies =
            listOf(
                incomplete("DONE"),
                incomplete("NEW_STEP"),
                """{"code":"SIGNUP_INCOMPLETE","message":"x"}""",
                """{"code":"DOCTOR_VIEW_CONSENT_REQUIRED","message":"x"}""",
                "<html>502</html>",
                "",
            )

        bodies.forEach { body -> assertNull(readSignupStageMismatch(body), body) }
    }

    @Test
    fun rejectedRequest_notifiesStageAndStillReturnsError() =
        runTest {
            val storage = module { single<SecureStorage> { InMemorySecureStorage() } }
            val server = module { single<HttpClientEngine> { rejectingServer() } }
            val config = AppConfig(baseUrl = "https://example.invalid/", useMock = false)
            val koin = koinApplication { modules(coreModule(config), storage, server) }.koin
            koin.get<TokenStore>().save(AuthTokens(accessToken = "access-1", refreshToken = "refresh-1"))
            val stages = mutableListOf<SignupStage>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                koin.get<SignupStageMismatchNotifier>().events.collect { stages += it }
            }
            val client = koin.get<HttpClient>()

            assertIs<ApiResult.ServerError>(safeApiCall<Unit> { client.get("missing") })
            assertTrue(stages.isEmpty())

            val result = assertIs<ApiResult.ServerError>(safeApiCall<Unit> { client.get("home") })

            // 만료된 토큰을 갱신해 다시 요청한 뒤의 거절도 알림
            assertEquals("SIGNUP_INCOMPLETE", result.error.code)
            assertEquals(listOf(SignupStage.BASIC_INFO_PENDING), stages)
            koin.close()
        }

    /** 처음 토큰은 만료됐다고 하고, 새 토큰으로 요청하면 가입을 마치지 않았다고 거절하는 가짜 서버 */
    private fun rejectingServer() =
        MockEngine { request ->
            val json = headersOf(HttpHeaders.ContentType, "application/json")
            when {
                request.url.encodedPath == "/auth/refresh" -> {
                    respond(REFRESHED, HttpStatusCode.OK, json)
                }

                request.headers[HttpHeaders.Authorization] == "Bearer access-1" -> {
                    respond("""{"code":"ACCESS_TOKEN_EXPIRED","message":"x"}""", HttpStatusCode.Unauthorized, json)
                }

                request.url.encodedPath == "/missing" -> {
                    respond("""{"code":"NOT_FOUND","message":"x"}""", HttpStatusCode.NotFound, json)
                }

                else -> {
                    respond(incomplete("PROFILE"), HttpStatusCode.Forbidden, json)
                }
            }
        }

    private fun incomplete(step: String): String = """{"code":"SIGNUP_INCOMPLETE","message":"가입 미완료","details":{"signup_step":"$step"}}"""

    private companion object {
        const val REFRESHED =
            """{"access_token":"access-2","refresh_token":"refresh-2","expires_in":3600,"refresh_expires_in":5184000,"signup_step":"PROFILE"}"""
    }
}
