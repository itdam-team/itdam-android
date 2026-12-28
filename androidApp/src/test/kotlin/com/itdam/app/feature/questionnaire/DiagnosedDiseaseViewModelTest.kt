package com.itdam.app.feature.questionnaire

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeMedicationBundleRepository
import com.itdam.app.data.fake.FakeMedicationStore
import com.itdam.app.data.fake.FakeQuestionnaireRepository
import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.repository.QuestionnaireRepository
import com.itdam.app.domain.rule.QuestionnaireLimits
import com.itdam.app.domain.rule.QuestionnaireStatusLoader
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class DiagnosedDiseaseViewModelTest {
    private val timeProvider = FixedTimeProvider(Instant.parse("2026-12-22T01:00:00Z"))
    private val store = FakeMedicationStore(timeProvider)
    private val questionnaire = FakeQuestionnaireRepository(store)
    private val response = CompletableDeferred<ApiResult<Unit>>()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // 저장과 건너뛰기의 응답이 늦는 저장소
    private val slowRepository =
        object : QuestionnaireRepository by questionnaire {
            override suspend fun saveDiagnosedDiseases(
                presence: PresenceAnswer,
                diseaseNames: List<String>,
            ): ApiResult<Unit> = response.await()
        }

    private fun changedViewModel() =
        DiagnosedDiseaseViewModel(slowRepository, QuestionnaireStatusLoader(questionnaire, FakeMedicationBundleRepository(store)))
            .apply {
                start()
                selectPresence(PresenceAnswer.NO)
            }

    private fun openedViewModel() =
        DiagnosedDiseaseViewModel(
            questionnaire,
            QuestionnaireStatusLoader(questionnaire, FakeMedicationBundleRepository(store)),
        ).apply { start() }

    @Test
    fun insertingIntoFullDiseaseName_keepsWrittenName() {
        val viewModel = openedViewModel()
        val full = "가".repeat(QuestionnaireLimits.DISEASE_NAME_MAX_LENGTH - 1) + "끝"

        listOf(full, "새$full").forEach(viewModel::changeNewDiseaseName)

        assertEquals(full, viewModel.uiState.value.newDiseaseName)
    }

    @Test
    fun open_selectsYesUnlessNoIsSaved() =
        runTest {
            val unanswered = openedViewModel()
            questionnaire.skip(QuestionnaireItem.DIAGNOSED_DISEASE)
            val skipped = openedViewModel()

            listOf(unanswered, skipped).forEach { viewModel ->
                assertEquals(PresenceAnswer.YES, viewModel.uiState.value.answer.presence)
                assertFalse(viewModel.uiState.value.canGoNext)
                // 고친 것이 없으면 묻지 않고 나감
                assertFalse(viewModel.requestLeave())
            }

            questionnaire.saveDiagnosedDiseases(PresenceAnswer.NO, emptyList())
            assertEquals(
                PresenceAnswer.NO,
                openedViewModel()
                    .uiState.value.answer.presence,
            )
        }

    @Test
    fun choosingNo_asksOnLeaveUntilYesIsChosenAgain() =
        runTest {
            val viewModel = openedViewModel()

            viewModel.selectPresence(PresenceAnswer.NO)
            assertTrue(viewModel.requestLeave())
            viewModel.dismissLeaveDialog()

            viewModel.selectPresence(PresenceAnswer.YES)
            assertFalse(viewModel.requestLeave())
        }

    @Test
    fun open_showsPresetDiseasesThenCustomOnes() =
        runTest {
            val presets = questionnaire.getDiseaseNames().getOrNull().orEmpty()
            questionnaire.saveDiagnosedDiseases(PresenceAnswer.YES, listOf(DISEASE_NAME, "가상병"))

            val state = openedViewModel().uiState.value

            assertEquals(presets + "가상병", state.diseaseOptions)
            assertEquals(setOf(DISEASE_NAME, "가상병"), state.answer.selectedDiseases)
        }

    @Test
    fun diseaseNamesFailure_showsRetryAndRecovers() {
        var fails = true
        val flaky =
            object : QuestionnaireRepository by questionnaire {
                override suspend fun getDiseaseNames(): ApiResult<List<String>> =
                    if (fails) ApiResult.NetworkError(IllegalStateException()) else questionnaire.getDiseaseNames()
            }
        val viewModel =
            DiagnosedDiseaseViewModel(flaky, QuestionnaireStatusLoader(questionnaire, FakeMedicationBundleRepository(store)))
        viewModel.start()
        assertEquals(LoadState.LoadFailed, viewModel.uiState.value.loadState)

        fails = false
        viewModel.load()
        assertEquals(LoadState.Loaded, viewModel.uiState.value.loadState)
    }

    @Test
    fun addingNameThatDiffersOnlyInSpaces_selectsExistingChip() {
        val viewModel = openedViewModel()

        viewModel.add("가상 병")
        viewModel.add("가상병")
        viewModel.add("고 혈압")

        val answer = viewModel.uiState.value.answer
        assertEquals(listOf("가상 병"), answer.customDiseases)
        assertEquals(setOf("가상 병", DISEASE_NAME), answer.selectedDiseases)
    }

    @Test
    fun newDiseaseName_isLimited() {
        val viewModel = openedViewModel()
        viewModel.openAddSheet()

        viewModel.changeNewDiseaseName("가".repeat(QuestionnaireLimits.DISEASE_NAME_MAX_LENGTH + 1))

        assertEquals(QuestionnaireLimits.DISEASE_NAME_MAX_LENGTH, viewModel.uiState.value.newDiseaseName.length)
    }

    @Test
    fun skip_keepsDiseasesAlreadySaved() =
        runTest {
            questionnaire.saveDiagnosedDiseases(PresenceAnswer.YES, listOf(DISEASE_NAME))
            val viewModel = openedViewModel()

            viewModel.skip()

            assertEquals(DiagnosedDiseaseEvent.Skipped(QuestionnaireItem.DRUG_REACTION), viewModel.events.first())
            assertEquals(
                setOf(DISEASE_NAME),
                openedViewModel()
                    .uiState.value.answer.selectedDiseases,
            )
        }

    private fun DiagnosedDiseaseViewModel.add(name: String) {
        openAddSheet()
        changeNewDiseaseName(name)
        addDisease()
    }

    @Test
    fun leavingWhileSavingOrSkipping_isIgnoredUntilItFails() =
        runTest {
            val saving = changedViewModel().apply { goNext() }
            val skipping = changedViewModel().apply { skip() }

            listOf(saving, skipping).forEach { viewModel ->
                assertTrue(viewModel.uiState.value.isSaving)
                // 참이면 화면에 머묾
                assertTrue(viewModel.requestLeave())
                assertFalse(viewModel.uiState.value.isLeaveDialogOpen)
            }

            response.complete(ApiResult.NetworkError(IllegalStateException()))

            listOf(saving, skipping).forEach { viewModel ->
                assertEquals(DiagnosedDiseaseEvent.SaveFailed, viewModel.events.first())
                assertTrue(viewModel.requestLeave())
                assertTrue(viewModel.uiState.value.isLeaveDialogOpen)
            }
        }

    @Test
    fun inputWhileSaving_isIgnored() =
        runTest {
            val viewModel = changedViewModel()
            viewModel.selectPresence(PresenceAnswer.YES)
            viewModel.toggleDisease(DISEASE_NAME)
            viewModel.goNext()
            val saving = viewModel.uiState.value
            assertTrue(saving.isSaving)

            viewModel.selectPresence(PresenceAnswer.NO)
            viewModel.toggleDisease(DISEASE_NAME)
            viewModel.openAddSheet()
            viewModel.changeNewDiseaseName("가상 병명")
            viewModel.addDisease()
            assertEquals(saving, viewModel.uiState.value)

            response.complete(ApiResult.Success(Unit))

            assertEquals(DiagnosedDiseaseEvent.GoToRecords, viewModel.events.first())
            assertFalse(viewModel.uiState.value.hasChanges)
        }

    @Test
    fun savingWithLeaveDialogOpen_isIgnoredUntilDismissed() =
        runTest {
            val viewModel = changedViewModel()
            viewModel.requestLeave()
            val asking = viewModel.uiState.value
            assertTrue(asking.isLeaveDialogOpen)

            viewModel.goNext()
            viewModel.skip()
            assertEquals(asking, viewModel.uiState.value)

            viewModel.dismissLeaveDialog()
            viewModel.goNext()

            assertTrue(viewModel.uiState.value.isSaving)
        }

    private companion object {
        const val DISEASE_NAME = "고혈압"
    }
}
