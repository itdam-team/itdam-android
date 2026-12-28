package com.itdam.app.feature.visit

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeVisitRepository
import com.itdam.app.domain.model.BloodPressure
import com.itdam.app.domain.model.MedicationChange
import com.itdam.app.domain.model.NextVisitAnswer
import com.itdam.app.domain.model.VisitDisease
import com.itdam.app.domain.model.VisitMemo
import com.itdam.app.domain.model.VisitSchedule
import com.itdam.app.domain.model.VisitSummary
import com.itdam.app.domain.repository.VisitRepository
import com.itdam.app.domain.rule.VisitSummaryLimits
import com.itdam.app.domain.rule.VitalsInputProblem
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class VisitSummaryViewModelTest {
    // 앱 기준 시간대로 2026-11-20 10:00, mock 예시 지난 진료 하나는 요약을 저장했고 하나는 저장하지 않음
    private val timeProvider = FixedTimeProvider(Instant.parse("2026-11-20T01:00:00Z"))
    private val repository = SwitchableSummaryRepository(FakeVisitRepository(timeProvider))
    private val today = LocalDate(year = 2026, month = 11, day = 20)
    private val nextDate = LocalDate(year = 2027, month = 2, day = 22)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(visitId: String) =
        VisitSummaryViewModel(visitId = visitId, visitRepository = repository, timeProvider = timeProvider)

    private suspend fun createTodayVisit(disease: VisitDisease? = VisitDisease.HYPERTENSION): String =
        repository.createVisitSchedule(VisitSchedule(hospitalText = "예시내과", date = today, disease = disease)).getOrNull()!!

    @Test
    fun insertingIntoFullText_keepsWrittenText() =
        runTest {
            val viewModel = viewModel(createTodayVisit())
            val explanation = "가".repeat(VisitSummaryLimits.HEARD_EXPLANATION_MAX_LENGTH - 1) + "끝"
            val prepNote = "가".repeat(VisitSummaryLimits.NEXT_VISIT_PREP_NOTE_MAX_LENGTH - 1) + "끝"

            listOf(explanation, "새$explanation").forEach(viewModel::changeHeardExplanation)
            listOf(prepNote, "새$prepNote").forEach(viewModel::changeNextVisitPrepNote)

            assertEquals(explanation, viewModel.uiState.value.heardExplanation)
            assertEquals(prepNote, viewModel.uiState.value.nextVisitPrepNote)
        }

    @Test
    fun open_fillsVitalsWrittenInCheatSheet() =
        runTest {
            val id = createTodayVisit()
            repository.saveVisitMemo(id, VisitMemo(bloodPressure = BloodPressure(systolic = 128, diastolic = 78)))

            val state = viewModel(id).uiState.value

            assertTrue(state.showsBloodPressure)
            assertFalse(state.showsBloodSugar)
            assertEquals("128", state.vitals.systolicText)
            assertNull(state.nextVisit)
            assertFalse(state.hasUnsavedChanges)
        }

    @Test
    fun open_savedSummaryFillsEveryField() =
        runTest {
            val state = viewModel(SUMMARIZED_VISIT_ID).uiState.value

            assertEquals("78", state.vitals.diastolicText)
            assertEquals("혈압약은 용량 그대로 먹기", state.heardExplanation)
            assertEquals(MedicationChange.SAME, state.medicationChange)
            assertTrue(state.showsNextVisitFields)
            assertEquals(LocalDate(year = 2026, month = 11, day = 22), state.nextVisitDate)
            assertFalse(state.hasUnsavedChanges)
        }

    @Test
    fun save_todayVisitFirstTimeAsksBeforeSaving() =
        runTest {
            val id = createTodayVisit()
            val viewModel = viewModel(id)

            viewModel.requestSave()
            assertTrue(viewModel.uiState.value.isEndDialogOpen)
            viewModel.dismissEndDialog()
            assertNull(repository.getVisitSummary(id).getOrNull()!!.savedAt)

            viewModel.requestSave()
            viewModel.confirmEnd()

            assertEquals(VisitSummaryEvent.Saved, viewModel.events.first())
            assertFalse(viewModel.uiState.value.isEndDialogOpen)
            assertTrue(repository.getVisitSummary(id).getOrNull()!!.savedAt != null)
        }

    @Test
    fun save_pastOrAlreadySavedVisitSkipsQuestion() =
        runTest {
            listOf(SUMMARIZED_VISIT_ID, UNSUMMARIZED_VISIT_ID).forEach { id ->
                val viewModel = viewModel(id)
                viewModel.requestSave()
                assertFalse(viewModel.uiState.value.isEndDialogOpen)
                assertEquals(VisitSummaryEvent.Saved, viewModel.events.first())
            }
        }

    @Test
    fun save_storesFieldsAndCreatesNextVisit() =
        runTest {
            val viewModel = viewModel(UNSUMMARIZED_VISIT_ID)
            viewModel.changeHeardExplanation("용량 그대로")
            viewModel.toggleMedicationChange(MedicationChange.CHANGED)
            assertTrue(viewModel.uiState.value.showsMedicationRegister)
            viewModel.toggleNextVisit(NextVisitAnswer.SCHEDULED)
            viewModel.selectNextVisitDate(nextDate)
            viewModel.selectNextVisitTime(LocalTime(hour = 10, minute = 30))
            viewModel.changeNextVisitPrepNote("공복으로 오기")

            viewModel.requestSave()

            assertEquals(VisitSummaryEvent.Saved, viewModel.events.first())
            val saved = repository.getVisitSummary(UNSUMMARIZED_VISIT_ID).getOrNull()!!
            assertEquals("용량 그대로", saved.heardExplanation)
            assertEquals(MedicationChange.CHANGED, saved.medicationChange)
            assertEquals("공복으로 오기", saved.nextVisitPrepNote)
            val next =
                repository
                    .getUpcomingVisitCards()
                    .getOrNull()
                    .orEmpty()
                    .single { it.date == nextDate }
            assertEquals("예시정형외과", next.hospitalName)
        }

    @Test
    fun nextVisitDate_ignoresPastDateAndKeepsValueWhileSwitchingAnswer() =
        runTest {
            val viewModel = viewModel(UNSUMMARIZED_VISIT_ID)
            viewModel.toggleNextVisit(NextVisitAnswer.SCHEDULED)
            viewModel.openCalendar()
            viewModel.selectNextVisitDate(LocalDate(year = 2026, month = 11, day = 19))
            assertNull(viewModel.uiState.value.nextVisitDate)

            viewModel.selectNextVisitDate(nextDate)
            viewModel.toggleNextVisit(NextVisitAnswer.UNDECIDED)
            assertFalse(viewModel.uiState.value.showsNextVisitFields)
            assertNull(viewModel.uiState.value.editedSummary.nextVisitDate)

            viewModel.toggleNextVisit(NextVisitAnswer.SCHEDULED)
            assertEquals(nextDate, viewModel.uiState.value.nextVisitDate)
            // 고른 칩을 다시 누르면 풀림
            viewModel.toggleNextVisit(NextVisitAnswer.SCHEDULED)
            assertNull(viewModel.uiState.value.nextVisit)
        }

    @Test
    fun nextVisit_isLockedOnceItsDateComes() =
        runTest {
            val writing = viewModel(UNSUMMARIZED_VISIT_ID)
            writing.toggleNextVisit(NextVisitAnswer.SCHEDULED)
            // 아직 저장하지 않은 날짜는 오늘을 골라도 고칠 수 있음
            writing.selectNextVisitDate(today)
            assertTrue(writing.uiState.value.canEditNextVisit)
            writing.selectNextVisitDate(nextDate)
            writing.selectNextVisitTime(LocalTime(hour = 10, minute = 30))
            writing.requestSave()
            assertTrue(viewModel(UNSUMMARIZED_VISIT_ID).uiState.value.canEditNextVisit)

            // 다음 예약 당일인 2027-02-22와 그 뒤 2027-03-01
            listOf("2027-02-22T01:00:00Z", "2027-03-01T01:00:00Z").forEach { now ->
                timeProvider.instant = Instant.parse(now)
                val reopened = viewModel(UNSUMMARIZED_VISIT_ID)
                assertFalse(reopened.uiState.value.canEditNextVisit)

                // 다른 칸은 그대로 고쳐 저장되고 다음 예약은 바뀌지 않음
                reopened.changeHeardExplanation(now)
                reopened.requestSave()
                assertEquals(VisitSummaryEvent.Saved, reopened.events.first())
                val saved = repository.getVisitSummary(UNSUMMARIZED_VISIT_ID).getOrNull()!!
                assertEquals(now, saved.heardExplanation)
                assertEquals(nextDate, saved.nextVisitDate)
                assertEquals(LocalTime(hour = 10, minute = 30), saved.nextVisitTime)
            }
        }

    @Test
    fun bloodPressure_needsBothValuesBeforeSaving() =
        runTest {
            val viewModel = viewModel(createTodayVisit())
            viewModel.changeVitals { it.withSystolic("128") }

            assertEquals(VitalsInputProblem.BLOOD_PRESSURE_INCOMPLETE, viewModel.uiState.value.vitalsProblem)
            viewModel.requestSave()
            assertFalse(viewModel.uiState.value.isEndDialogOpen)
        }

    @Test
    fun savedBloodPressure_cannotBeCleared() =
        runTest {
            val id = createTodayVisit()
            repository.saveVisitMemo(id, VisitMemo(bloodPressure = BloodPressure(systolic = 128, diastolic = 78)))
            val viewModel = viewModel(id)

            viewModel.changeVitals { it.withSystolic("").withDiastolic("") }

            assertEquals(VitalsInputProblem.BLOOD_PRESSURE_CLEARED, viewModel.uiState.value.vitalsProblem)
            viewModel.requestSave()
            assertFalse(viewModel.uiState.value.isEndDialogOpen)
        }

    @Test
    fun leave_asksOnlyWhenSomethingChanged() =
        runTest {
            val viewModel = viewModel(createTodayVisit())
            assertFalse(viewModel.requestLeave(VisitSummaryLeaveTarget.BACK))

            // 혈압을 하나만 적은 것도 고친 값
            viewModel.changeVitals { it.withSystolic("128") }
            assertTrue(viewModel.requestLeave(VisitSummaryLeaveTarget.CLOSE))
            assertEquals(VisitSummaryLeaveTarget.CLOSE, viewModel.uiState.value.leaveTarget)
            viewModel.dismissLeaveDialog()

            viewModel.changeVitals { it.withSystolic("") }
            assertFalse(viewModel.requestLeave(VisitSummaryLeaveTarget.BACK))
            viewModel.changeHeardExplanation("용량 그대로")
            assertTrue(viewModel.requestLeave(VisitSummaryLeaveTarget.BACK))
        }

    @Test
    fun delete_removesVisitAfterConfirm() =
        runTest {
            val viewModel = viewModel(SUMMARIZED_VISIT_ID)
            viewModel.requestDelete()
            assertTrue(viewModel.uiState.value.isDeleteDialogOpen)

            viewModel.delete()

            assertEquals(VisitSummaryEvent.Deleted, viewModel.events.first())
            assertIs<ApiResult.UnknownError>(repository.getVisitSchedule(SUMMARIZED_VISIT_ID))
        }

    @Test
    fun save_sendsSavedOnceAndCanBeTriedAgainAfterFailure() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = viewModel(UNSUMMARIZED_VISIT_ID)
            val events = mutableListOf<VisitSummaryEvent>()
            backgroundScope.launch { viewModel.events.toList(events) }

            repository.isFailing = true
            viewModel.requestSave()
            repository.isFailing = false
            viewModel.requestSave()
            // 저장에 성공해 화면이 넘어가는 동안 또 누름
            viewModel.requestSave()

            assertEquals(listOf(VisitSummaryEvent.SaveFailed, VisitSummaryEvent.Saved), events)
        }

    @Test
    fun delete_twice_sendsDeletedOnce() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = viewModel(SUMMARIZED_VISIT_ID)
            val events = mutableListOf<VisitSummaryEvent>()
            backgroundScope.launch { viewModel.events.toList(events) }

            viewModel.requestDelete()
            viewModel.delete()
            viewModel.delete()

            assertEquals(listOf<VisitSummaryEvent>(VisitSummaryEvent.Deleted), events)
        }

    @Test
    fun failures_showRetryAndKeepInput() =
        runTest {
            repository.isFailing = true
            val viewModel = viewModel(UNSUMMARIZED_VISIT_ID)
            assertTrue(viewModel.uiState.value.isLoadFailed)

            repository.isFailing = false
            viewModel.load()
            assertFalse(viewModel.uiState.value.isLoadFailed)

            viewModel.changeHeardExplanation("용량 그대로")
            repository.isFailing = true
            viewModel.requestSave()

            assertEquals(VisitSummaryEvent.SaveFailed, viewModel.events.first())
            assertEquals("용량 그대로", viewModel.uiState.value.heardExplanation)
            assertFalse(viewModel.uiState.value.isSaving)
        }

    @Test
    fun leavingWhileSavingOrDeleting_isIgnoredUntilItFails() =
        runTest {
            val response = CompletableDeferred<Unit>()
            // 저장과 삭제의 응답이 늦고 실패하는 저장소
            val slowRepository =
                object : VisitRepository by repository {
                    override suspend fun saveVisitSummary(
                        visitId: String,
                        summary: VisitSummary,
                    ): ApiResult<Unit> = deleteVisitSchedule(visitId)

                    override suspend fun deleteVisitSchedule(visitId: String): ApiResult<Unit> {
                        response.await()
                        return ApiResult.NetworkError(IllegalStateException())
                    }
                }

            fun slowViewModel() =
                VisitSummaryViewModel(visitId = SUMMARIZED_VISIT_ID, visitRepository = slowRepository, timeProvider = timeProvider)
            val saving = slowViewModel()
            saving.changeHeardExplanation("용량 그대로")
            saving.requestSave()
            val deleting = slowViewModel()
            deleting.delete()

            listOf(saving, deleting).forEach { viewModel ->
                assertTrue(viewModel.uiState.value.isSaving)
                VisitSummaryLeaveTarget.entries.forEach { target ->
                    // 참이면 화면에 머묾
                    assertTrue(viewModel.requestLeave(target))
                    assertNull(viewModel.uiState.value.leaveTarget)
                }
            }

            response.complete(Unit)

            assertTrue(saving.requestLeave(VisitSummaryLeaveTarget.BACK))
            assertEquals(VisitSummaryLeaveTarget.BACK, saving.uiState.value.leaveTarget)
            // 고친 것이 없으면 묻지 않고 나감
            assertFalse(deleting.requestLeave(VisitSummaryLeaveTarget.BACK))
        }

    @Test
    fun inputWhileSaving_isIgnored() =
        runTest {
            val viewModel = savingNeverEndsViewModel()
            viewModel.changeHeardExplanation("용량 그대로")
            viewModel.requestSave()
            val saving = viewModel.uiState.value
            assertTrue(saving.isSaving)

            viewModel.changeHeardExplanation("저장 중에 고친 설명")
            viewModel.changeVitals { it.withSystolic("140") }
            MedicationChange.entries.forEach(viewModel::toggleMedicationChange)
            viewModel.toggleNextVisit(NextVisitAnswer.entries.first())
            viewModel.selectNextVisitDate(nextDate)
            viewModel.selectNextVisitTime(LocalTime(hour = 10, minute = 0))
            viewModel.toggleTimeChips()
            viewModel.changeNextVisitPrepNote("저장 중에 적은 준비물")
            viewModel.openCalendar()
            viewModel.requestDelete()

            assertEquals(saving, viewModel.uiState.value)
        }

    @Test
    fun saveWithLeaveDialogOpen_isIgnoredUntilDismissed() =
        runTest {
            val viewModel = savingNeverEndsViewModel()
            viewModel.changeHeardExplanation("용량 그대로")
            viewModel.requestLeave(VisitSummaryLeaveTarget.BACK)
            val asking = viewModel.uiState.value
            assertEquals(VisitSummaryLeaveTarget.BACK, asking.leaveTarget)

            viewModel.requestSave()
            viewModel.confirmEnd()
            assertEquals(asking, viewModel.uiState.value)

            viewModel.dismissLeaveDialog()
            viewModel.requestSave()

            assertTrue(viewModel.uiState.value.isSaving)
        }

    @Test
    fun saveWithDeleteDialogOpen_isIgnoredUntilDismissed() =
        runTest {
            val viewModel = savingNeverEndsViewModel()
            viewModel.requestDelete()
            val asking = viewModel.uiState.value
            assertTrue(asking.isDeleteDialogOpen)

            viewModel.requestSave()
            assertEquals(asking, viewModel.uiState.value)

            viewModel.dismissDeleteDialog()
            viewModel.requestSave()

            assertTrue(viewModel.uiState.value.isSaving)
        }

    // 저장을 처리하는 동안에 머무는 화면
    private fun savingNeverEndsViewModel(): VisitSummaryViewModel {
        val slowRepository =
            object : VisitRepository by repository {
                override suspend fun saveVisitSummary(
                    visitId: String,
                    summary: VisitSummary,
                ): ApiResult<Unit> = awaitCancellation()
            }
        return VisitSummaryViewModel(visitId = SUMMARIZED_VISIT_ID, visitRepository = slowRepository, timeProvider = timeProvider)
    }

    private companion object {
        const val SUMMARIZED_VISIT_ID = "sample-visit-past-1"
        const val UNSUMMARIZED_VISIT_ID = "sample-visit-past-2"
    }
}

/** [isFailing]이면 요약 조회와 저장이 실패하는 저장소 */
private class SwitchableSummaryRepository(
    private val delegate: VisitRepository,
) : VisitRepository by delegate {
    var isFailing = false

    override suspend fun getVisitSummary(visitId: String): ApiResult<VisitSummary> =
        if (isFailing) ApiResult.UnknownError(IllegalStateException("조회 실패")) else delegate.getVisitSummary(visitId)

    override suspend fun saveVisitSummary(
        visitId: String,
        summary: VisitSummary,
    ): ApiResult<Unit> =
        if (isFailing) ApiResult.UnknownError(IllegalStateException("저장 실패")) else delegate.saveVisitSummary(visitId, summary)
}
