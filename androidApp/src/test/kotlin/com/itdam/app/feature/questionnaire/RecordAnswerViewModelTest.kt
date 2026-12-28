package com.itdam.app.feature.questionnaire

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeAccount
import com.itdam.app.data.fake.FakeMedicationBundleRepository
import com.itdam.app.data.fake.FakeMedicationStore
import com.itdam.app.data.fake.FakeQuestionnaireRepository
import com.itdam.app.data.fake.FakeSignupRepository
import com.itdam.app.domain.model.DrugReactionRecord
import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.model.RecordAnswer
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
class RecordAnswerViewModelTest {
    private val timeProvider = FixedTimeProvider(Instant.parse("2026-12-22T01:00:00Z"))
    private val store = FakeMedicationStore(timeProvider)
    private val questionnaire = FakeQuestionnaireRepository(store)
    private val response = CompletableDeferred<ApiResult<RecordAnswer<DrugReactionRecord>>>()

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
            override suspend fun saveDrugReactions(answer: RecordAnswer<DrugReactionRecord>): ApiResult<RecordAnswer<DrugReactionRecord>> =
                response.await()
        }

    // 01-07 ~ 01-10이 함께 쓰는 처리라 01-07로 확인
    private fun changedViewModel() =
        DrugReactionViewModel(slowRepository, QuestionnaireStatusLoader(questionnaire, FakeMedicationBundleRepository(store)))
            .apply {
                start()
                selectPresence(PresenceAnswer.NO)
            }

    private fun openedViewModel() =
        DrugReactionViewModel(
            questionnaire,
            QuestionnaireStatusLoader(questionnaire, FakeMedicationBundleRepository(store)),
        ).apply { start() }

    @Test
    fun insertingIntoFullDraft_keepsWrittenText() {
        val viewModel = openedViewModel()
        val symptom = "가".repeat(QuestionnaireLimits.SYMPTOM_MAX_LENGTH - 1) + "끝"
        val drugName = "가".repeat(QuestionnaireLimits.DRUG_NAME_MAX_LENGTH - 1) + "끝"
        val full = RecordDraft(primary = symptom, secondary = drugName)

        listOf(full, RecordDraft(primary = "새$symptom", secondary = "새$drugName")).forEach {
            viewModel.changeNewDraft(it)
            viewModel.changeEditingDraft(it)
        }

        assertEquals(full, viewModel.uiState.value.newDraft)
        assertEquals(full, viewModel.uiState.value.editingDraft)
    }

    @Test
    fun open_selectsYesUnlessNoIsSaved() =
        runTest {
            val unanswered = openedViewModel()
            questionnaire.skip(QuestionnaireItem.DRUG_REACTION)
            val skipped = openedViewModel()

            listOf(unanswered, skipped).forEach { viewModel ->
                assertEquals(PresenceAnswer.YES, viewModel.uiState.value.presence)
                assertFalse(viewModel.uiState.value.canGoNext)
                // 고친 것이 없으면 묻지 않고 나감
                assertFalse(viewModel.requestLeave())
            }

            questionnaire.saveDrugReactions(RecordAnswer(PresenceAnswer.NO, emptyList()))
            assertEquals(PresenceAnswer.NO, openedViewModel().uiState.value.presence)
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
                assertEquals(RecordAnswerEvent.SaveFailed, viewModel.events.first())
                assertTrue(viewModel.requestLeave())
                assertTrue(viewModel.uiState.value.isLeaveDialogOpen)
            }
        }

    @Test
    fun inputWhileSaving_isIgnored() =
        runTest {
            val viewModel = changedViewModel()
            viewModel.selectPresence(PresenceAnswer.YES)
            listOf("가상 증상 1", "가상 증상 2").forEach {
                viewModel.changeNewDraft(RecordDraft(primary = it))
                viewModel.addRecord()
            }
            viewModel.startEdit(0)
            viewModel.goNext()
            val saving = viewModel.uiState.value
            assertTrue(saving.isSaving)

            viewModel.changeEditingDraft(RecordDraft(primary = "저장 중에 고친 증상"))
            viewModel.finishEdit()
            viewModel.requestDelete()
            viewModel.confirmDelete()
            viewModel.cancelEdit()
            viewModel.startEdit(1)
            viewModel.changeNewDraft(RecordDraft(primary = "저장 중에 적은 증상"))
            viewModel.addRecord()
            viewModel.openPeriodPicker(PeriodTarget.NEW)
            viewModel.selectPresence(PresenceAnswer.NO)
            assertEquals(saving, viewModel.uiState.value)

            response.complete(ApiResult.Success(RecordAnswer(PresenceAnswer.YES, listOf(DrugReactionRecord(null, "가상 증상", id = "1")))))

            assertEquals(RecordAnswerEvent.Saved, viewModel.events.first())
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

    @Test
    fun savingWithDeleteDialogOpen_isIgnoredUntilDismissed() =
        runTest {
            val viewModel = changedViewModel()
            viewModel.selectPresence(PresenceAnswer.YES)
            viewModel.changeNewDraft(RecordDraft(primary = "가상 증상"))
            viewModel.addRecord()
            viewModel.startEdit(0)
            viewModel.requestDelete()
            val asking = viewModel.uiState.value
            assertEquals(0, asking.deletingIndex)

            viewModel.goNext()
            viewModel.skip()
            assertEquals(asking, viewModel.uiState.value)

            viewModel.dismissDelete()
            viewModel.goNext()

            assertTrue(viewModel.uiState.value.isSaving)
        }

    @Test
    fun savingAgainAfterEdit_keepsSameRecords() =
        runTest {
            val viewModel = openedViewModel()
            listOf("가상 증상 1", "가상 증상 2").forEach { viewModel.add(it) }
            viewModel.saveAndWait()
            val firstIds = savedRecords().map { it.id }

            // 저장한 뒤 돌아와 하나를 고치고 하나를 더함
            viewModel.startEdit(0)
            viewModel.changeEditingDraft(
                viewModel.uiState.value.editingDraft
                    .copy(primary = "고친 증상"),
            )
            viewModel.finishEdit()
            viewModel.add("가상 증상 3")
            viewModel.saveAndWait()

            assertEquals(listOf("고친 증상", "가상 증상 2", "가상 증상 3"), savedRecords().map { it.symptom })
            assertEquals(firstIds, savedRecords().take(2).map { it.id })
            assertFalse(viewModel.uiState.value.hasChanges)
        }

    @Test
    fun recordsKeptOnScreenAfterNo_areSavedAsNewOnes() =
        runTest {
            val viewModel = openedViewModel()
            viewModel.add("가상 증상")
            viewModel.saveAndWait()

            viewModel.selectPresence(PresenceAnswer.NO)
            viewModel.saveAndWait()

            // 서버에서 지워진 기록의 id를 다시 보내면 저장이 거절됨
            assertEquals(
                listOf(null),
                viewModel.uiState.value.records
                    .map { it.id },
            )
        }

    @Test
    fun skip_keepsRecordsAlreadySaved() =
        runTest {
            val viewModel = openedViewModel()
            viewModel.add("가상 증상")
            viewModel.saveAndWait()

            viewModel.skip()

            assertEquals(RecordAnswerEvent.Skipped(QuestionnaireItem.SURGERY_HOSPITALIZATION), viewModel.events.first())
            assertEquals(listOf("가상 증상"), savedRecords().map { it.symptom })
        }

    @Test
    fun drafts_areLimitedOnEveryScreen() {
        val loader = QuestionnaireStatusLoader(questionnaire, FakeMedicationBundleRepository(store))
        val signup = FakeSignupRepository(FakeAccount())
        val tooLong = "가".repeat(QuestionnaireLimits.SYMPTOM_MAX_LENGTH + 1)
        val screens =
            listOf(
                DrugReactionViewModel(questionnaire, loader) to
                    (QuestionnaireLimits.SYMPTOM_MAX_LENGTH to QuestionnaireLimits.DRUG_NAME_MAX_LENGTH),
                HospitalizationViewModel(questionnaire, signup, timeProvider, loader) to
                    (QuestionnaireLimits.HOSPITALIZATION_REASON_MAX_LENGTH to QuestionnaireLimits.HOSPITAL_NAME_MAX_LENGTH),
                MedicalDeviceViewModel(questionnaire, signup, timeProvider, loader) to
                    (QuestionnaireLimits.DEVICE_TYPE_MAX_LENGTH to QuestionnaireLimits.DEVICE_NOTE_MAX_LENGTH),
            )

        screens.forEach { (viewModel, limits) ->
            viewModel.changeNewDraft(RecordDraft(primary = tooLong, secondary = tooLong))
            viewModel.changeEditingDraft(RecordDraft(primary = tooLong, secondary = tooLong))

            val state = viewModel.uiState.value
            listOf(state.newDraft, state.editingDraft).forEach {
                assertEquals(limits, it.primary.length to it.secondary.length)
            }
        }
        // 수술은 비워 둘 수 있는 글자 칸이 없음
        val surgery = SurgeryViewModel(questionnaire, signup, timeProvider, loader)
        surgery.changeNewDraft(RecordDraft(primary = tooLong))
        assertEquals(
            QuestionnaireLimits.SURGERY_NAME_MAX_LENGTH,
            surgery.uiState.value.newDraft.primary.length,
        )
    }

    private fun DrugReactionViewModel.add(symptom: String) {
        changeNewDraft(RecordDraft(primary = symptom))
        addRecord()
    }

    private suspend fun DrugReactionViewModel.saveAndWait() {
        goNext()
        assertEquals(RecordAnswerEvent.Saved, events.first())
    }

    private suspend fun savedRecords(): List<DrugReactionRecord> =
        questionnaire
            .getDrugReactions()
            .getOrNull()
            ?.records
            .orEmpty()
}
