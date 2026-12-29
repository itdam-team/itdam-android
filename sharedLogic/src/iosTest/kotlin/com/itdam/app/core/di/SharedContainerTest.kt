package com.itdam.app.core.di

import com.itdam.app.core.config.AppConfig
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.SystemTimeProvider
import com.itdam.app.domain.model.LoginProvider
import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.model.QuestionnaireItemStatus
import com.itdam.app.domain.model.RecordAnswer
import com.itdam.app.domain.model.SignupStage
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame

class SharedContainerTest {
    @Test
    fun useMock_providesEverything() {
        assertProvidesEverything(container(useMock = true))
    }

    @Test
    fun useServer_providesEverything() {
        assertProvidesEverything(container(useMock = false))
    }

    @Test
    fun sameContainer_returnsSameRepository() {
        val container = container()

        assertSame(container.authRepository, container.authRepository)
        assertSame(container.medicationBundleRepository, container.medicationBundleRepository)
    }

    @Test
    fun fakeAccount_isProvidedOnlyWithMock() {
        assertNotNull(container(useMock = true).fakeAccount)
        assertNull(container(useMock = false).fakeAccount)
    }

    @Test
    fun changingFakeAccountStage_changesStageOfAuthRepository() =
        runTest {
            val container = container()

            container.fakeAccount?.changeStage(SignupStage.COMPLETED)

            assertEquals(ApiResult.Success(SignupStage.COMPLETED), container.authRepository.currentStage())
        }

    @Test
    fun questionnaireStatusLoader_readsAnswersOfSameContainer() =
        runTest {
            val container = container()

            container.questionnaireRepository.saveDrugReactions(RecordAnswer(PresenceAnswer.SKIPPED, emptyList()))

            val statuses =
                container.questionnaireStatusLoader
                    .load()
                    .getOrNull()
                    .orEmpty()
            assertEquals(QuestionnaireItemStatus.SKIPPED, statuses[QuestionnaireItem.DRUG_REACTION])
        }

    @Test
    fun twoContainers_doNotShareMockData() =
        runTest {
            val first = container()
            val second = container()

            first.authRepository.login(LoginProvider.KAKAO, "social-token")

            assertEquals(ApiResult.Success(SignupStage.CONSENT_PENDING), first.authRepository.currentStage())
            assertEquals(ApiResult.Success(SignupStage.NOT_LOGGED_IN), second.authRepository.currentStage())
        }

    /** 등록이 빠진 것이 있으면 꺼낼 때 예외가 나서 실패 */
    private fun assertProvidesEverything(container: SharedContainer) {
        assertNotNull(container.authRepository)
        assertNotNull(container.signupRepository)
        assertNotNull(container.questionnaireRepository)
        assertNotNull(container.visitRepository)
        assertNotNull(container.shareLinkRepository)
        assertNotNull(container.medicationCheckRepository)
        assertNotNull(container.medicationBundleRepository)
        assertNotNull(container.drugSearchRepository)
        assertNotNull(container.envelopeReadRepository)
        assertNotNull(container.healthCardRepository)
        assertNotNull(container.healthCardSharingRepository)
        assertNotNull(container.notificationRepository)
        assertNotNull(container.questionnaireStatusLoader)
        assertIs<SystemTimeProvider>(container.timeProvider)
    }

    private fun container(useMock: Boolean = true): SharedContainer = SharedContainer(AppConfig(baseUrl = TEST_BASE_URL, useMock = useMock))

    private companion object {
        const val TEST_BASE_URL = "https://example.invalid/"
    }
}
