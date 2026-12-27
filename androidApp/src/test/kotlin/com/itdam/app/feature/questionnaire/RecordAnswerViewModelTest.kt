package com.itdam.app.feature.questionnaire

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.map
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeMedicationBundleRepository
import com.itdam.app.data.fake.FakeMedicationStore
import com.itdam.app.data.fake.FakeQuestionnaireRepository
import com.itdam.app.domain.model.DrugReactionRecord
import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.model.RecordAnswer
import com.itdam.app.domain.repository.QuestionnaireRepository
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

            override suspend fun skipItem(item: QuestionnaireItem): ApiResult<Unit> = response.await().map { }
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
    fun open_selectsYesUnlessNoIsSaved() =
        runTest {
            val unanswered = openedViewModel()
            questionnaire.skipItem(QuestionnaireItem.DRUG_REACTION)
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
}
