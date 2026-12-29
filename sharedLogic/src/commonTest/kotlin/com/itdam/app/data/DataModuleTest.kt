package com.itdam.app.data

import com.itdam.app.core.auth.InMemorySecureStorage
import com.itdam.app.core.auth.SecureStorage
import com.itdam.app.core.config.AppConfig
import com.itdam.app.core.di.coreModule
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.data.fake.FakeAuthRepository
import com.itdam.app.data.fake.FakeDrugSearchRepository
import com.itdam.app.data.fake.FakeEnvelopeReadRepository
import com.itdam.app.data.fake.FakeHealthCardRepository
import com.itdam.app.data.fake.FakeHealthCardSharingRepository
import com.itdam.app.data.fake.FakeMedicationBundleRepository
import com.itdam.app.data.fake.FakeMedicationCheckRepository
import com.itdam.app.data.fake.FakeNotificationRepository
import com.itdam.app.data.fake.FakeQuestionnaireRepository
import com.itdam.app.data.fake.FakeShareLinkRepository
import com.itdam.app.data.fake.FakeSignupRepository
import com.itdam.app.data.fake.FakeVisitRepository
import com.itdam.app.data.remote.RemoteAuthRepository
import com.itdam.app.data.remote.RemoteDrugSearchRepository
import com.itdam.app.data.remote.RemoteHealthCardRepository
import com.itdam.app.data.remote.RemoteHealthCardSharingRepository
import com.itdam.app.data.remote.RemoteMedicationBundleRepository
import com.itdam.app.data.remote.RemoteMedicationCheckRepository
import com.itdam.app.data.remote.RemoteQuestionnaireRepository
import com.itdam.app.data.remote.RemoteShareLinkRepository
import com.itdam.app.data.remote.RemoteSignupRepository
import com.itdam.app.data.remote.RemoteVisitRepository
import com.itdam.app.domain.model.LoginProvider
import com.itdam.app.domain.model.ServiceConsent
import com.itdam.app.domain.model.SignupStage
import com.itdam.app.domain.repository.AuthRepository
import com.itdam.app.domain.repository.DrugSearchRepository
import com.itdam.app.domain.repository.EnvelopeReadRepository
import com.itdam.app.domain.repository.HealthCardRepository
import com.itdam.app.domain.repository.HealthCardSharingRepository
import com.itdam.app.domain.repository.MedicationBundleRepository
import com.itdam.app.domain.repository.MedicationCheckRepository
import com.itdam.app.domain.repository.NotificationRepository
import com.itdam.app.domain.repository.QuestionnaireRepository
import com.itdam.app.domain.repository.ShareLinkRepository
import com.itdam.app.domain.repository.SignupRepository
import com.itdam.app.domain.repository.VisitRepository
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.encodedPath
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import org.koin.core.Koin
import org.koin.core.module.Module
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class DataModuleTest {
    @Test
    fun useMock_registersMockRepositories() {
        withKoin(dataModule(config(useMock = true))) { koin -> assertAllMock(koin) }
    }

    @Test
    fun useServer_usesServerForConnectedFeaturesAndKeepsMockForOthers() {
        withKoin(dataModule(config(useMock = false))) { koin ->
            assertIs<RemoteAuthRepository>(koin.get<AuthRepository>())
            assertIs<RemoteSignupRepository>(koin.get<SignupRepository>())
            assertIs<RemoteQuestionnaireRepository>(koin.get<QuestionnaireRepository>())
            assertIs<RemoteMedicationBundleRepository>(koin.get<MedicationBundleRepository>())
            assertIs<RemoteMedicationCheckRepository>(koin.get<MedicationCheckRepository>())
            assertIs<RemoteVisitRepository>(koin.get<VisitRepository>())
            assertIs<RemoteDrugSearchRepository>(koin.get<DrugSearchRepository>())
            assertIs<RemoteHealthCardRepository>(koin.get<HealthCardRepository>())
            assertIs<RemoteHealthCardSharingRepository>(koin.get<HealthCardSharingRepository>())
            assertIs<RemoteShareLinkRepository>(koin.get<ShareLinkRepository>())
            assertMockWithoutServer(koin)
        }
    }

    @Test
    fun repository_useMock_registersMock() {
        withKoin(sampleModule(useMock = true)) { koin -> assertIs<MockSample>(koin.get<Sample>()) }
    }

    @Test
    fun repository_useServer_registersRemote() {
        withKoin(sampleModule(useMock = false)) { koin -> assertIs<RemoteSample>(koin.get<Sample>()) }
    }

    @Test
    fun repository_useServerWithoutRemote_registersMock() {
        val module = module { repository<Sample>(config(useMock = false), mock = { MockSample }) }
        withKoin(module) { koin -> assertIs<MockSample>(koin.get<Sample>()) }
    }

    @Test
    fun mockRepositoriesShareOneFakeAccount() =
        runTest {
            withKoin(dataModule(config(useMock = true))) { koin ->
                val auth = koin.get<AuthRepository>()
                val signup = koin.get<SignupRepository>()

                auth.login(LoginProvider.KAKAO, "social-token")
                signup.saveConsent(allAgreed, signup.getConsentDocuments().getOrNull()!!)

                assertEquals(ApiResult.Success(SignupStage.BASIC_INFO_PENDING), auth.currentStage())
            }
        }

    @Test
    fun useServer_loginHidesFakeRecordsOfPreviousAccount() =
        runTest {
            withKoin(dataModule(config(useMock = false)), loginServerModule()) { koin ->
                val auth = koin.get<AuthRepository>()
                val notifications = koin.get<NotificationRepository>()
                val initialSettings = notifications.getNotificationSettings().getOrNull()!!

                auth.login(LoginProvider.KAKAO, "social-token")
                notifications.saveNotificationSettings(isMedicationEnabled = false, isVisitEnabled = false)
                assertEquals(ApiResult.Success(Unit), auth.logout())

                assertEquals(ApiResult.Success(SignupStage.COMPLETED), auth.login(LoginProvider.GOOGLE, "social-token"))
                assertEquals(initialSettings, notifications.getNotificationSettings().getOrNull())
            }
        }

    /** 로그인은 토큰을 돌려주고 나머지 요청은 본문 없이 받아 주는 가짜 서버 */
    private fun loginServerModule(): Module =
        module {
            single<HttpClientEngine> {
                MockEngine { request ->
                    if (request.url.encodedPath.endsWith("/login")) {
                        respond(LOGIN_RESPONSE, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
                    } else {
                        respond("", HttpStatusCode.NoContent)
                    }
                }
            }
        }

    private fun assertAllMock(koin: Koin) {
        assertIs<FakeAuthRepository>(koin.get<AuthRepository>())
        assertIs<FakeSignupRepository>(koin.get<SignupRepository>())
        assertIs<FakeQuestionnaireRepository>(koin.get<QuestionnaireRepository>())
        assertIs<FakeMedicationBundleRepository>(koin.get<MedicationBundleRepository>())
        assertIs<FakeMedicationCheckRepository>(koin.get<MedicationCheckRepository>())
        assertIs<FakeVisitRepository>(koin.get<VisitRepository>())
        assertIs<FakeDrugSearchRepository>(koin.get<DrugSearchRepository>())
        assertIs<FakeHealthCardRepository>(koin.get<HealthCardRepository>())
        assertIs<FakeHealthCardSharingRepository>(koin.get<HealthCardSharingRepository>())
        assertIs<FakeShareLinkRepository>(koin.get<ShareLinkRepository>())
        assertMockWithoutServer(koin)
    }

    /** 서버 저장소가 아직 없는 기능 */
    private fun assertMockWithoutServer(koin: Koin) {
        assertIs<FakeEnvelopeReadRepository>(koin.get<EnvelopeReadRepository>())
        assertIs<FakeNotificationRepository>(koin.get<NotificationRepository>())
    }

    private fun sampleModule(useMock: Boolean): Module =
        module { repository<Sample>(config(useMock), mock = { MockSample }, remote = { RemoteSample }) }

    private fun config(useMock: Boolean): AppConfig = AppConfig(baseUrl = TEST_BASE_URL, useMock = useMock)

    private inline fun withKoin(
        vararg modules: Module,
        block: (Koin) -> Unit,
    ) {
        // 가짜 저장소가 쓰는 TimeProvider는 공통 계층에서 받음
        // 테스트에는 기기의 암호화 저장소가 없어 메모리 저장소로 바꿈
        val storage = module { single<SecureStorage> { InMemorySecureStorage() } }
        val koin = koinApplication { modules(coreModule(config(useMock = true)), storage, *modules) }.koin
        try {
            block(koin)
        } finally {
            koin.close()
        }
    }

    private interface Sample

    private object MockSample : Sample

    private object RemoteSample : Sample

    private companion object {
        const val TEST_BASE_URL = "https://example.invalid/"
        const val LOGIN_RESPONSE =
            """{"access_token":"access-1","refresh_token":"refresh-1","expires_in":3600,"refresh_expires_in":5184000,"signup_step":"DONE"}"""
        val allAgreed =
            ServiceConsent(isFourteenOrOlder = true, termsOfService = true, privacyPolicy = true, healthInformation = true)
    }
}
