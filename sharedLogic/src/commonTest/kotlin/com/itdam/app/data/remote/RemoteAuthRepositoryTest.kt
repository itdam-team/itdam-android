package com.itdam.app.data.remote

import com.itdam.app.core.auth.AuthTokens
import com.itdam.app.core.auth.DeviceIdStore
import com.itdam.app.core.auth.InMemorySecureStorage
import com.itdam.app.core.auth.SecureTokenStore
import com.itdam.app.core.auth.SessionExpirationNotifier
import com.itdam.app.core.config.AppConfig
import com.itdam.app.core.network.AppJson
import com.itdam.app.core.network.createHttpClient
import com.itdam.app.core.result.ApiResult
import com.itdam.app.data.local.testInputDraftRepository
import com.itdam.app.domain.model.LoginProvider
import com.itdam.app.domain.model.MedicationBundleDraft
import com.itdam.app.domain.model.SignupStage
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.encodedPath
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.io.IOException
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 응답 본문은 서버 명세 0.3.1의 예시를 따름 */
class RemoteAuthRepositoryTest {
    private val storage = InMemorySecureStorage()
    private val tokenStore = SecureTokenStore(storage, AppJson)
    private val deviceIdStore = DeviceIdStore(storage)
    private val drafts = testInputDraftRepository()
    private val draft =
        MedicationBundleDraft(
            bundleName = "가상 묶음",
            startDate = LocalDate(2026, 11, 20),
            isNotificationEnabled = null,
            medications = emptyList(),
        )
    private val tokens = AuthTokens(accessToken = "access-1", refreshToken = "refresh-1")

    // 요청마다의 응답, 테스트마다 바꿈
    private var answer: MockRequestHandleScope.(HttpRequestData) -> HttpResponseData = { respond("", HttpStatusCode.NotFound) }
    private val engine = MockEngine { request -> answer(request) }
    private val unauthenticatedClient = createHttpClient(engine = engine, config = config)
    private val repository =
        RemoteAuthRepository(
            client =
                createHttpClient(
                    engine = engine,
                    config = config,
                    authTokenProvider = RemoteAuthTokenProvider(unauthenticatedClient, tokenStore, SessionExpirationNotifier()),
                ),
            unauthenticatedClient = unauthenticatedClient,
            tokenStore = tokenStore,
            deviceIdStore = deviceIdStore,
            inputDraftRepository = drafts,
        )

    private val lastRequest: HttpRequestData
        get() = engine.requestHistory.last()

    @Test
    fun login_sendsTokenAndDeviceIdThenKeepsLogin() =
        runTest {
            answer = { respondJson(loginResponse(signupStep = "PROFILE")) }

            val result = repository.login(LoginProvider.KAKAO, "kakao-token")

            assertEquals(ApiResult.Success(SignupStage.BASIC_INFO_PENDING), result)
            assertEquals("/auth/kakao/login", lastRequest.url.encodedPath)
            assertNull(lastRequest.headers[HttpHeaders.Authorization])
            val body = AppJson.parseToJsonElement(lastRequest.bodyText()).jsonObject
            assertEquals("kakao-token", body.getValue("provider_token").jsonPrimitive.content)
            assertEquals(deviceIdStore.getOrCreate(), body.getValue("device_id").jsonPrimitive.content)
            // 앱을 다시 열어도 로그인이 유지됨
            assertEquals(tokens, SecureTokenStore(storage, AppJson).load())
        }

    @Test
    fun rejectedSocialToken_staysLoggedOut() =
        runTest {
            answer = { respondError(HttpStatusCode.Unauthorized, "SOCIAL_TOKEN_INVALID") }

            val result = assertIs<ApiResult.ServerError>(repository.login(LoginProvider.GOOGLE, "google-token"))

            assertEquals("SOCIAL_TOKEN_INVALID", result.error.code)
            assertEquals("/auth/google/login", lastRequest.url.encodedPath)
            assertNull(tokenStore.load())
        }

    @Test
    fun storedLogin_isCheckedWithoutRequest() =
        runTest {
            assertFalse(repository.hasStoredLogin())

            tokenStore.save(tokens)
            assertTrue(repository.hasStoredLogin())

            tokenStore.clear()
            assertFalse(repository.hasStoredLogin())
            assertTrue(engine.requestHistory.isEmpty())
        }

    @Test
    fun unreadableTokens_areNotStoredLogin() =
        runTest {
            storage.values[SecureTokenStore.TOKENS_KEY] = "읽을 수 없는 값"

            assertFalse(repository.hasStoredLogin())
        }

    @Test
    fun currentStage_withoutTokens_isNotLoggedInWithoutRequest() =
        runTest {
            assertEquals(ApiResult.Success(SignupStage.NOT_LOGGED_IN), repository.currentStage())
            assertTrue(engine.requestHistory.isEmpty())
        }

    @Test
    fun currentStage_followsServerSignupStep() =
        runTest {
            tokenStore.save(tokens)
            val stages =
                mapOf(
                    "CONSENT" to SignupStage.CONSENT_PENDING,
                    "PROFILE" to SignupStage.BASIC_INFO_PENDING,
                    "DONE" to SignupStage.COMPLETED,
                )

            stages.forEach { (step, stage) ->
                answer = { respondJson("""{"signup_step":"$step","profile":null}""") }
                assertEquals(ApiResult.Success(stage), repository.currentStage(), step)
            }
            assertEquals("Bearer access-1", lastRequest.headers[HttpHeaders.Authorization])
        }

    @Test
    fun currentStage_withFilledProfile_isRead() =
        runTest {
            tokenStore.save(tokens)
            val profile = """{"name":"홍길동","birth_date":"1958-03-02","sex":"M","blood_abo":"A","blood_rh":"POS"}"""
            answer = { respondJson("""{"signup_step":"DONE","profile":$profile}""") }

            assertEquals(ApiResult.Success(SignupStage.COMPLETED), repository.currentStage())
        }

    @Test
    fun currentStage_whenLoginIsRevoked_isNotLoggedIn() =
        runTest {
            tokenStore.save(tokens)
            answer = { request ->
                val code = if (request.url.encodedPath == "/auth/refresh") "REFRESH_TOKEN_INVALID" else "ACCESS_TOKEN_INVALID"
                respondError(HttpStatusCode.Unauthorized, code)
            }

            assertEquals(ApiResult.Success(SignupStage.NOT_LOGGED_IN), repository.currentStage())
            assertNull(tokenStore.load())
        }

    @Test
    fun currentStage_withoutConnection_failsAndKeepsLogin() =
        runTest {
            tokenStore.save(tokens)
            answer = { throw IOException("연결 실패") }

            assertIs<ApiResult.NetworkError>(repository.currentStage())
            assertEquals(tokens, tokenStore.load())
        }

    @Test
    fun logout_sendsDeviceAndRefreshTokenThenRemovesTokens() =
        runTest {
            tokenStore.save(tokens)
            drafts.saveDraft(draft)
            val deviceId = deviceIdStore.getOrCreate()
            answer = { respond("", HttpStatusCode.NoContent) }

            assertEquals(ApiResult.Success(Unit), repository.logout())

            assertEquals("/auth/logout", lastRequest.url.encodedPath)
            assertEquals("""{"device_id":"$deviceId","refresh_token":"refresh-1"}""", lastRequest.bodyText())
            assertNull(tokenStore.load())
            assertNull(drafts.getDraft(draft.key))
            // 다시 로그인해도 같은 기기로 봄
            assertEquals(deviceId, deviceIdStore.getOrCreate())
        }

    @Test
    fun failedLogoutOrWithdrawal_keepsLogin() =
        runTest {
            tokenStore.save(tokens)
            drafts.saveDraft(draft)
            answer = { throw IOException("연결 실패") }
            assertIs<ApiResult.NetworkError>(repository.logout())

            answer = { respondError(HttpStatusCode.InternalServerError, "INTERNAL_ERROR") }
            assertIs<ApiResult.ServerError>(repository.withdraw())

            assertEquals(tokens, tokenStore.load())
            assertEquals(draft, drafts.getDraft(draft.key))
        }

    @Test
    fun withdraw_deletesAccountThenRemovesTokens() =
        runTest {
            tokenStore.save(tokens)
            drafts.saveDraft(draft)
            answer = { respond("", HttpStatusCode.NoContent) }

            assertEquals(ApiResult.Success(Unit), repository.withdraw())

            assertEquals(HttpMethod.Delete, lastRequest.method)
            assertEquals("/me", lastRequest.url.encodedPath)
            assertNull(tokenStore.load())
            assertNull(drafts.getDraft(draft.key))
        }

    private suspend fun HttpRequestData.bodyText(): String = body.toByteArray().decodeToString()

    private fun loginResponse(signupStep: String): String =
        """{"access_token":"access-1","refresh_token":"refresh-1","expires_in":3600,"refresh_expires_in":5184000,"signup_step":"$signupStep"}"""

    private fun MockRequestHandleScope.respondJson(body: String): HttpResponseData = respond(body, HttpStatusCode.OK, jsonHeaders)

    private fun MockRequestHandleScope.respondError(
        status: HttpStatusCode,
        code: String,
    ): HttpResponseData = respond("""{"code":"$code","message":"개발자용 설명"}""", status, jsonHeaders)

    private companion object {
        val config = AppConfig(baseUrl = "https://example.invalid/", useMock = false)
        val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
    }
}
