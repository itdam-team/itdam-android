package com.itdam.app.feature.healthcard

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeAccount
import com.itdam.app.data.fake.FakeHealthCardRepository
import com.itdam.app.data.fake.FakeHealthCardSharingRepository
import com.itdam.app.data.fake.FakeHealthCardSharingStore
import com.itdam.app.data.fake.FakeMedicationBundleRepository
import com.itdam.app.data.fake.FakeMedicationStore
import com.itdam.app.data.fake.FakeQuestionnaireRepository
import com.itdam.app.data.fake.FakeSignupRepository
import com.itdam.app.domain.model.HealthCard
import com.itdam.app.domain.model.HealthCardEntryState
import com.itdam.app.domain.model.HealthCardSharingItem
import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.model.SignupStage
import com.itdam.app.domain.repository.HealthCardRepository
import com.itdam.app.domain.repository.HealthCardSharingRepository
import com.itdam.app.domain.rule.QuestionnaireStatusLoader
import com.itdam.app.feature.questionnaire.LoadState
import com.itdam.app.feature.questionnaire.skip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class HealthCardViewModelTest {
    private val timeProvider = FixedTimeProvider(Instant.parse("2026-12-22T01:00:00Z"))
    private val account = FakeAccount().apply { changeStage(SignupStage.COMPLETED) }
    private val medicationStore = FakeMedicationStore(timeProvider)
    private val questionnaire = FakeQuestionnaireRepository(medicationStore)
    private val bundles = FakeMedicationBundleRepository(medicationStore)
    private val sharing = FakeHealthCardSharingRepository(FakeHealthCardSharingStore(timeProvider))
    private val healthCard = FakeHealthCardRepository(FakeSignupRepository(account), questionnaire, bundles, timeProvider)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(
        healthCardRepository: HealthCardRepository = healthCard,
        sharingRepository: HealthCardSharingRepository = sharing,
    ) = HealthCardViewModel(
        healthCardRepository = healthCardRepository,
        sharingRepository = sharingRepository,
        statusLoader = QuestionnaireStatusLoader(questionnaire, bundles),
    )

    @Test
    fun load_showsCardAndFirstUnansweredItem() =
        runTest {
            questionnaire.saveDiagnosedDiseases(PresenceAnswer.NO, emptyList())
            questionnaire.skip(QuestionnaireItem.DRUG_REACTION)
            val viewModel = viewModel()

            viewModel.load()

            val state = viewModel.uiState.value
            assertEquals(LoadState.Loaded, state.loadState)
            assertEquals("홍길동", state.card?.basicInfo?.name)
            assertEquals(2, state.answeredCount)
            assertEquals(QuestionnaireItem.SURGERY_HOSPITALIZATION, state.firstUnansweredItem)
        }

    @Test
    fun everyItemAnswered_hidesCompleteGuide() =
        runTest {
            QuestionnaireItem.entries.forEach { questionnaire.skip(it) }
            val viewModel = viewModel()

            viewModel.load()

            assertNull(viewModel.uiState.value.firstUnansweredItem)
        }

    @Test
    fun reload_reflectsChangedAnswersAndSharing() =
        runTest {
            val viewModel = viewModel()
            viewModel.load()
            assertFalse(viewModel.uiState.value.isPrivate(HealthCardSharingItem.DISEASES))

            questionnaire.saveDiagnosedDiseases(PresenceAnswer.NO, emptyList())
            sharing.saveVisibleItems(setOf(HealthCardSharingItem.MEDICATIONS))
            viewModel.load()

            val state = viewModel.uiState.value
            assertEquals(
                HealthCardEntryState.NONE,
                state.card
                    ?.diseases
                    ?.state,
            )
            assertTrue(state.isPrivate(HealthCardSharingItem.DISEASES))
            assertFalse(state.isPrivate(HealthCardSharingItem.MEDICATIONS))
        }

    @Test
    fun loadFailure_showsRetryOnlyBeforeFirstCard() {
        var fails = true
        val flaky =
            object : HealthCardRepository {
                override suspend fun getHealthCard(): ApiResult<HealthCard> =
                    if (fails) ApiResult.NetworkError(IllegalStateException()) else healthCard.getHealthCard()
            }
        val viewModel = viewModel(healthCardRepository = flaky)
        viewModel.load()
        assertEquals(LoadState.LoadFailed, viewModel.uiState.value.loadState)

        fails = false
        viewModel.load()
        val card = assertNotNull(viewModel.uiState.value.card)

        // 한 번 불러온 뒤에는 실패해도 마지막 내용을 그대로 보여 줌
        fails = true
        viewModel.load()
        assertEquals(LoadState.Loaded, viewModel.uiState.value.loadState)
        assertEquals(card, viewModel.uiState.value.card)
    }

    @Test
    fun sharingFailure_doesNotShowCardWithoutPrivateMarks() {
        val failing =
            object : HealthCardSharingRepository by sharing {
                override suspend fun getSharingSettings() = ApiResult.NetworkError(IllegalStateException())
            }
        val viewModel = viewModel(sharingRepository = failing)

        viewModel.load()

        assertEquals(LoadState.LoadFailed, viewModel.uiState.value.loadState)
    }

    @Test
    fun expandedSection_survivesReloadAndResetsOnCollapse() {
        val viewModel = viewModel()
        viewModel.load()

        viewModel.toggleExpanded(HealthCardSharingItem.MEDICATIONS)
        viewModel.toggleExpanded(HealthCardSharingItem.DRUG_REACTIONS)
        viewModel.toggleExpanded(HealthCardSharingItem.DRUG_REACTIONS)
        assertEquals(setOf(HealthCardSharingItem.MEDICATIONS), viewModel.uiState.value.expandedItems)

        // 화면을 돌리면 시트를 펼친 채 다시 조회함
        viewModel.load()
        assertEquals(setOf(HealthCardSharingItem.MEDICATIONS), viewModel.uiState.value.expandedItems)

        viewModel.collapseSections()
        assertEquals(emptySet(), viewModel.uiState.value.expandedItems)
    }
}
