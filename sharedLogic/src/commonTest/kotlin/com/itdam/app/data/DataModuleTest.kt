package com.itdam.app.data

import com.itdam.app.core.config.AppConfig
import com.itdam.app.core.di.coreModule
import com.itdam.app.data.fake.FakeAccount
import com.itdam.app.data.fake.FakeAuthRepository
import com.itdam.app.data.fake.FakeMedicationBundleRepository
import com.itdam.app.data.fake.FakeMedicationCheckRepository
import com.itdam.app.data.fake.FakeQuestionnaireRepository
import com.itdam.app.data.fake.FakeSignupRepository
import com.itdam.app.data.fake.FakeVisitRepository
import com.itdam.app.domain.repository.AuthRepository
import com.itdam.app.domain.repository.MedicationBundleRepository
import com.itdam.app.domain.repository.MedicationCheckRepository
import com.itdam.app.domain.repository.QuestionnaireRepository
import com.itdam.app.domain.repository.SignupRepository
import com.itdam.app.domain.repository.VisitRepository
import org.koin.core.Koin
import org.koin.dsl.koinApplication
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertSame

class DataModuleTest {
    @Test
    fun useMock_registersMockRepositories() {
        withKoin(useMock = true) { koin -> assertAllMock(koin) }
    }

    @Test
    fun useServer_keepsMockForFeaturesWithoutServerRepository() {
        withKoin(useMock = false) { koin -> assertAllMock(koin) }
    }

    @Test
    fun mockRepositoriesShareOneFakeAccount() {
        withKoin(useMock = true) { koin ->
            assertSame(koin.get<FakeAccount>(), koin.get<FakeAccount>())
        }
    }

    private fun assertAllMock(koin: Koin) {
        assertIs<FakeAuthRepository>(koin.get<AuthRepository>())
        assertIs<FakeSignupRepository>(koin.get<SignupRepository>())
        assertIs<FakeQuestionnaireRepository>(koin.get<QuestionnaireRepository>())
        assertIs<FakeMedicationBundleRepository>(koin.get<MedicationBundleRepository>())
        assertIs<FakeVisitRepository>(koin.get<VisitRepository>())
        assertIs<FakeMedicationCheckRepository>(koin.get<MedicationCheckRepository>())
    }

    private fun withKoin(
        useMock: Boolean,
        block: (Koin) -> Unit,
    ) {
        val config = AppConfig(baseUrl = TEST_BASE_URL, useMock = useMock)
        val koin = koinApplication { modules(coreModule(config), dataModule(config)) }.koin
        try {
            block(koin)
        } finally {
            koin.close()
        }
    }

    private companion object {
        const val TEST_BASE_URL = "https://example.invalid/"
    }
}
