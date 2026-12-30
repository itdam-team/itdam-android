package com.itdam.app.data

import com.itdam.app.core.auth.InMemorySecureStorage
import com.itdam.app.core.auth.SecureStorage
import com.itdam.app.core.config.AppConfig
import com.itdam.app.core.di.DraftStorage
import com.itdam.app.core.di.coreModule
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.domain.model.BasicInfo
import com.itdam.app.domain.model.DrugReactionRecord
import com.itdam.app.domain.model.Gender
import com.itdam.app.domain.model.LoginProvider
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.RecordAnswer
import com.itdam.app.domain.model.SignupStage
import com.itdam.app.domain.repository.AuthRepository
import com.itdam.app.domain.repository.HealthCardSharingRepository
import com.itdam.app.domain.repository.MedicationBundleRepository
import com.itdam.app.domain.repository.NotificationRepository
import com.itdam.app.domain.repository.QuestionnaireRepository
import com.itdam.app.domain.repository.SignupRepository
import com.itdam.app.domain.repository.VisitRepository
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.koin.core.Koin
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 로그아웃과 탈퇴 뒤에 남는 기록 확인 */
class WithdrawalTest {
    private val config = AppConfig(baseUrl = "https://example.invalid/", useMock = true)

    // 테스트에는 기기의 암호화 저장소가 없어 메모리 저장소로 바꿈
    private val storage =
        module {
            single<SecureStorage> { InMemorySecureStorage() }
            single<SecureStorage>(DraftStorage) { InMemorySecureStorage() }
        }
    private val koin: Koin = koinApplication { modules(coreModule(config), storage, dataModule(config)) }.koin
    private val auth = koin.get<AuthRepository>()
    private val signup = koin.get<SignupRepository>()
    private val questionnaire = koin.get<QuestionnaireRepository>()
    private val medications = koin.get<MedicationBundleRepository>()
    private val visits = koin.get<VisitRepository>()
    private val sharing = koin.get<HealthCardSharingRepository>()
    private val notifications = koin.get<NotificationRepository>()

    @AfterTest
    fun tearDown() {
        koin.close()
    }

    private suspend fun bundles(): List<MedicationBundle> = medications.getBundles().getOrNull()!!

    private suspend fun visitCount(): Int =
        visits
            .getAllVisitCards()
            .getOrNull()!!
            .size

    private suspend fun signUpAndWriteRecords() {
        auth.login(LoginProvider.KAKAO, "social-token")
        signup.saveBasicInfo(basicInfo)
        questionnaire.saveDrugReactions(RecordAnswer(PresenceAnswer.YES, listOf(DrugReactionRecord("가상약X정", "가상 증상"))))
        medications.deleteBundle(bundles().first().id)
        visits.deleteVisitSchedule(
            visits
                .getAllVisitCards()
                .getOrNull()!!
                .first()
                .id,
        )
        sharing.withdrawDoctorViewConsent()
        notifications.saveNotificationSettings(isMedicationEnabled = false, isVisitEnabled = false)
    }

    @Test
    fun logout_keepsRecordsForNextLogin() =
        runTest {
            signUpAndWriteRecords()

            auth.logout()
            assertEquals(ApiResult.Success(SignupStage.NOT_LOGGED_IN), auth.currentStage())

            assertEquals(ApiResult.Success(SignupStage.COMPLETED), auth.login(LoginProvider.KAKAO, "social-token"))
            assertEquals(basicInfo, signup.getBasicInfo().getOrNull())
            assertEquals(PresenceAnswer.YES, questionnaire.getDrugReactions().getOrNull()?.presence)
        }

    @Test
    fun withdraw_returnsEverythingToInitialState() =
        runTest {
            val initialBundles = bundles()
            val initialVisitCount = visitCount()
            signUpAndWriteRecords()

            auth.withdraw()

            assertEquals(ApiResult.Success(SignupStage.NOT_LOGGED_IN), auth.currentStage())
            assertEquals(ApiResult.Success(SignupStage.CONSENT_PENDING), auth.login(LoginProvider.KAKAO, "social-token"))
            assertNull(signup.getBasicInfo().getOrNull())
            assertEquals(PresenceAnswer.UNANSWERED, questionnaire.getDrugReactions().getOrNull()?.presence)
            assertEquals(initialBundles, bundles())
            assertEquals(initialVisitCount, visitCount())
            assertNotNull(sharing.getSharingSettings().getOrNull()?.consentedOn)
            assertTrue(notifications.getNotificationSettings().getOrNull()!!.isMedicationEnabled)
        }

    private val basicInfo =
        BasicInfo(
            name = "가상 이름",
            birthDate = LocalDate(year = 1980, month = 1, day = 1),
            gender = Gender.FEMALE,
            aboBloodType = null,
            rhType = null,
        )
}
