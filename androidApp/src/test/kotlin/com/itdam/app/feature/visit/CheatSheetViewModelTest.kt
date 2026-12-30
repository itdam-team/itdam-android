package com.itdam.app.feature.visit

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeVisitRepository
import com.itdam.app.domain.model.BloodPressure
import com.itdam.app.domain.model.BloodSugar
import com.itdam.app.domain.model.BloodSugarTiming
import com.itdam.app.domain.model.VisitCardStatus
import com.itdam.app.domain.model.VisitDisease
import com.itdam.app.domain.model.VisitMemo
import com.itdam.app.domain.model.VisitSchedule
import com.itdam.app.domain.repository.VisitRepository
import com.itdam.app.domain.rule.VisitMemoLimits
import com.itdam.app.domain.rule.VitalsInputProblem
import com.itdam.app.feature.testInputDraftSaver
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
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class CheatSheetViewModelTest {
    // 앱 기준 시간대로 2026-11-20 10:00, mock 첫 예시 진료는 이틀 뒤 고혈압 진료이고 질문 둘 · 메모 하나를 적어 둠
    private val timeProvider = FixedTimeProvider(Instant.parse("2026-11-20T01:00:00Z"))
    private val repository = FakeVisitRepository(timeProvider)
    private val today = LocalDate(year = 2026, month = 11, day = 20)
    private val later = LocalDate(year = 2026, month = 12, day = 1)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(
        visitId: String = SAMPLE_VISIT_ID,
        isWritingAhead: Boolean = true,
    ) = CheatSheetViewModel(
        visitId = visitId,
        isWritingAhead = isWritingAhead,
        visitRepository = repository,
        inputDraftSaver = testInputDraftSaver(),
    )

    private suspend fun createVisit(
        date: LocalDate = later,
        disease: VisitDisease? = null,
    ): String = repository.createVisitSchedule(VisitSchedule(hospitalText = "예시내과", date = date, disease = disease)).getOrNull()!!

    private suspend fun cardStatus(id: String): VisitCardStatus =
        repository
            .getUpcomingVisitCards()
            .getOrNull()
            .orEmpty()
            .single { it.id == id }
            .status

    @Test
    fun insertingIntoFullItem_keepsWrittenText() =
        runTest {
            val viewModel = viewModel(visitId = createVisit())
            val full = "가".repeat(VisitMemoLimits.ITEM_MAX_LENGTH - 1) + "끝"

            MemoSection.entries.forEach { section ->
                listOf(full, "새$full").forEach { viewModel.changeItem(MemoItemTarget(section, 0), it) }
            }

            assertEquals(listOf(full), viewModel.uiState.value.questions)
            assertEquals(
                listOf(full),
                viewModel.uiState.value.notes
                    .map { it.text },
            )
        }

    @Test
    fun visiting_showsSavedMemoAndRecordsVisitStartForTodayVisit() =
        runTest {
            val sample = viewModel(isWritingAhead = false).uiState.value
            assertEquals("예시내과", sample.hospitalText)
            assertEquals(2, sample.memo.questions.size)
            assertEquals(1, sample.memo.notes.size)

            val todayId = createVisit(date = today)
            viewModel(visitId = todayId, isWritingAhead = false)

            assertEquals(VisitCardStatus.VISIT_STARTED, cardStatus(todayId))
        }

    @Test
    fun writingAhead_startsWithOneEmptyRowPerSectionAndFillsSavedItems() =
        runTest {
            val empty = viewModel(visitId = createVisit()).uiState.value
            assertEquals(listOf(""), empty.questions)
            assertEquals(listOf(""), empty.notes.map { it.text })

            val sample = viewModel().uiState.value
            assertEquals(listOf("여기 아픈데 괜찮은 건가요?", "혈압약은 계속 먹나요?"), sample.questions)
            assertTrue(sample.showsBloodPressure)
            assertFalse(sample.showsBloodSugar)
        }

    @Test
    fun addItem_addsEmptyRowWithFocusUntilLimit() =
        runTest {
            val viewModel = viewModel(visitId = createVisit())

            viewModel.addItem(MemoSection.QUESTION)

            assertEquals(listOf("", ""), viewModel.uiState.value.questions)
            assertEquals(MemoItemTarget(MemoSection.QUESTION, 1), viewModel.uiState.value.focusTarget)
            viewModel.consumeFocusTarget()
            assertNull(viewModel.uiState.value.focusTarget)

            repeat(VisitMemoLimits.MAX_ITEMS) { viewModel.addItem(MemoSection.QUESTION) }

            assertEquals(VisitMemoLimits.MAX_ITEMS, viewModel.uiState.value.questions.size)
            assertFalse(viewModel.uiState.value.canAddQuestion)
        }

    @Test
    fun clearItem_removesRowOrClearsLastRow() =
        runTest {
            val viewModel = viewModel()

            viewModel.clearItem(MemoItemTarget(MemoSection.QUESTION, 0))
            assertEquals(listOf("혈압약은 계속 먹나요?"), viewModel.uiState.value.questions)

            viewModel.clearItem(MemoItemTarget(MemoSection.QUESTION, 0))
            assertEquals(listOf(""), viewModel.uiState.value.questions)
        }

    @Test
    fun changeItem_dropsLineBreaksAndLimitsLength() =
        runTest {
            val viewModel = viewModel(visitId = createVisit())

            viewModel.changeItem(MemoItemTarget(MemoSection.NOTE, 0), "줄\n바꿈" + "가".repeat(VisitMemoLimits.ITEM_MAX_LENGTH))

            val text =
                viewModel.uiState.value.notes
                    .single()
                    .text
            assertEquals(VisitMemoLimits.ITEM_MAX_LENGTH, text.length)
            assertTrue(text.startsWith("줄바꿈"))
        }

    @Test
    fun bloodPressure_needsBothValuesBeforeSaving() =
        runTest {
            val viewModel = viewModel(visitId = createVisit(disease = VisitDisease.HYPERTENSION))

            viewModel.changeVitals { it.withSystolic("128mm") }
            assertEquals("128", viewModel.uiState.value.vitals.systolicText)
            assertEquals(VitalsInputProblem.BLOOD_PRESSURE_INCOMPLETE, viewModel.uiState.value.vitalsProblem)
            assertFalse(viewModel.uiState.value.canSave)

            viewModel.changeVitals { it.withDiastolic("78") }
            assertNull(viewModel.uiState.value.vitalsProblem)
            assertTrue(viewModel.uiState.value.canSave)
        }

    @Test
    fun savedVitals_bloodPressureCannotBeClearedButBloodSugarCan() =
        runTest {
            val pressureId = createVisit(disease = VisitDisease.HYPERTENSION)
            repository.saveVisitMemo(pressureId, VisitMemo(bloodPressure = BloodPressure(systolic = 128, diastolic = 78)))
            val pressure = viewModel(visitId = pressureId)
            pressure.changeVitals { it.withSystolic("").withDiastolic("") }
            assertEquals(VitalsInputProblem.BLOOD_PRESSURE_CLEARED, pressure.uiState.value.vitalsProblem)
            assertFalse(pressure.uiState.value.canSave)

            val sugarId = createVisit(disease = VisitDisease.DIABETES)
            repository.saveVisitMemo(sugarId, VisitMemo(bloodSugar = BloodSugar(value = 110, timing = BloodSugarTiming.FASTING)))
            val sugar = viewModel(visitId = sugarId)
            sugar.changeVitals { VitalsInput() }
            assertTrue(sugar.uiState.value.canSave)
        }

    @Test
    fun save_storesRemainingItemsAndVitalsThenSendsSaved() =
        runTest {
            val id = createVisit(disease = VisitDisease.HYPERTENSION)
            val viewModel = viewModel(visitId = id)
            viewModel.changeItem(MemoItemTarget(MemoSection.QUESTION, 0), "질문")
            viewModel.changeVitals { it.withSystolic("128") }
            viewModel.changeVitals { it.withDiastolic("78") }

            viewModel.save()

            assertEquals(CheatSheetEvent.Saved, viewModel.events.first())
            val saved = repository.getVisitMemo(id).getOrNull()!!
            assertEquals(listOf("질문"), saved.questions)
            assertEquals(emptyList(), saved.notes)
            assertEquals(BloodPressure(systolic = 128, diastolic = 78), saved.bloodPressure)
            assertEquals(VisitCardStatus.AFTER_MEMO, cardStatus(id))
        }

    @Test
    fun save_failureSendsSaveFailed() =
        runTest {
            val viewModel = viewModel(visitId = "없는 id")

            viewModel.save()

            assertEquals(CheatSheetEvent.SaveFailed, viewModel.events.first())
        }

    @Test
    fun failedSave_blocksClearingBloodPressureThatWasStored() =
        runTest {
            val id = createVisit(disease = VisitDisease.HYPERTENSION)
            // 혈압은 저장하고 나머지는 실패하는 저장소
            val partlySaving =
                object : VisitRepository by repository {
                    override suspend fun saveVisitMemo(
                        visitId: String,
                        memo: VisitMemo,
                    ): ApiResult<Unit> {
                        repository.saveVisitMemo(visitId, VisitMemo(bloodPressure = memo.bloodPressure))
                        return ApiResult.NetworkError(IllegalStateException())
                    }
                }
            val viewModel =
                CheatSheetViewModel(
                    visitId = id,
                    isWritingAhead = true,
                    visitRepository = partlySaving,
                    inputDraftSaver = testInputDraftSaver(),
                )
            viewModel.changeItem(MemoItemTarget(MemoSection.QUESTION, 0), "질문")
            viewModel.changeVitals { it.withSystolic("130").withDiastolic("85") }

            viewModel.save()
            viewModel.changeVitals { VitalsInput() }

            assertEquals(VitalsInputProblem.BLOOD_PRESSURE_CLEARED, viewModel.uiState.value.vitalsProblem)
            assertEquals(listOf("질문"), viewModel.uiState.value.questions)
        }

    @Test
    fun save_sendsSavedOnceAndCanBeTriedAgainAfterFailure() =
        runTest(UnconfinedTestDispatcher()) {
            var saveCount = 0
            var isFailing = true
            val counting =
                object : VisitRepository by repository {
                    override suspend fun saveVisitMemo(
                        visitId: String,
                        memo: VisitMemo,
                    ): ApiResult<Unit> {
                        saveCount++
                        return if (isFailing) ApiResult.NetworkError(IllegalStateException()) else repository.saveVisitMemo(visitId, memo)
                    }
                }
            val viewModel =
                CheatSheetViewModel(
                    visitId = SAMPLE_VISIT_ID,
                    isWritingAhead = true,
                    visitRepository = counting,
                    inputDraftSaver = testInputDraftSaver(),
                )
            val events = mutableListOf<CheatSheetEvent>()
            backgroundScope.launch { viewModel.events.toList(events) }

            viewModel.save()
            isFailing = false
            viewModel.save()
            // 저장에 성공해 화면이 넘어가는 동안 또 누름
            viewModel.save()

            assertEquals(2, saveCount)
            assertEquals(listOf(CheatSheetEvent.SaveFailed, CheatSheetEvent.Saved), events)
        }

    @Test
    fun requestLeave_asksOnlyWhenSomethingChanged() =
        runTest {
            val viewModel = viewModel()
            assertFalse(viewModel.requestLeave(CheatSheetLeaveTarget.CLOSE))

            viewModel.changeItem(MemoItemTarget(MemoSection.NOTE, 0), "약 먹고 머리 아팠음, 저녁에는 괜찮아짐")

            assertTrue(viewModel.requestLeave(CheatSheetLeaveTarget.CLOSE))
            assertEquals(CheatSheetLeaveTarget.CLOSE, viewModel.uiState.value.leaveTarget)
            viewModel.dismissLeaveDialog()
            assertNull(viewModel.uiState.value.leaveTarget)
        }

    @Test
    fun requestLeave_asksWhenOnlyOneBloodPressureValueIsWritten() =
        runTest {
            val viewModel = viewModel()

            viewModel.changeVitals { it.withDiastolic("78") }
            assertTrue(viewModel.requestLeave(CheatSheetLeaveTarget.BACK))

            viewModel.changeVitals { it.withDiastolic("") }
            assertFalse(viewModel.requestLeave(CheatSheetLeaveTarget.BACK))
        }

    @Test
    fun requestLeave_asksWhenOnlyBloodSugarTimingIsChosen() =
        runTest {
            val viewModel = viewModel(visitId = createVisit(disease = VisitDisease.DIABETES))

            viewModel.changeVitals { it.withToggledTiming(BloodSugarTiming.FASTING) }
            assertTrue(viewModel.requestLeave(CheatSheetLeaveTarget.BACK))

            viewModel.changeVitals { it.withToggledTiming(BloodSugarTiming.FASTING) }
            assertFalse(viewModel.requestLeave(CheatSheetLeaveTarget.BACK))
        }

    @Test
    fun requestLeave_doesNotAskForSavedVitals() =
        runTest {
            val id = createVisit(disease = VisitDisease.HYPERTENSION)
            repository.saveVisitMemo(id, VisitMemo(bloodPressure = BloodPressure(systolic = 128, diastolic = 78)))

            assertFalse(viewModel(visitId = id).requestLeave(CheatSheetLeaveTarget.BACK))
        }

    @Test
    fun hiddenVitalsAfterChangingDisease_areNotUnsavedChanges() =
        runTest {
            val id = createVisit(disease = VisitDisease.HYPERTENSION)
            repository.saveVisitMemo(id, VisitMemo(bloodPressure = BloodPressure(systolic = 128, diastolic = 78)))
            repository.updateVisitSchedule(id, VisitSchedule(hospitalText = "예시내과", date = later, disease = VisitDisease.OTHER))

            assertFalse(viewModel(visitId = id).uiState.value.hasUnsavedChanges)
        }

    @Test
    fun leavingWhileSaving_isIgnoredUntilItFails() =
        runTest {
            val response = CompletableDeferred<ApiResult<Unit>>()
            // 저장 응답이 늦는 저장소
            val slowRepository =
                object : VisitRepository by repository {
                    override suspend fun saveVisitMemo(
                        visitId: String,
                        memo: VisitMemo,
                    ): ApiResult<Unit> = response.await()
                }
            val viewModel =
                CheatSheetViewModel(
                    visitId = SAMPLE_VISIT_ID,
                    isWritingAhead = true,
                    visitRepository = slowRepository,
                    inputDraftSaver = testInputDraftSaver(),
                )
            viewModel.changeVitals { it.withSystolic("128").withDiastolic("78") }
            viewModel.save()
            assertTrue(viewModel.uiState.value.isSaving)

            CheatSheetLeaveTarget.entries.forEach { target ->
                // 참이면 화면에 머묾
                assertTrue(viewModel.requestLeave(target))
                assertNull(viewModel.uiState.value.leaveTarget)
            }

            response.complete(ApiResult.NetworkError(IllegalStateException()))

            assertTrue(viewModel.requestLeave(CheatSheetLeaveTarget.BACK))
            assertEquals(CheatSheetLeaveTarget.BACK, viewModel.uiState.value.leaveTarget)
        }

    @Test
    fun inputWhileSaving_isIgnored() =
        runTest {
            val viewModel = savingNeverEndsViewModel()
            viewModel.changeVitals { it.withSystolic("128").withDiastolic("78") }
            viewModel.save()
            val saving = viewModel.uiState.value
            assertTrue(saving.isSaving)

            val firstQuestion = MemoItemTarget(MemoSection.QUESTION, index = 0)
            viewModel.changeItem(firstQuestion, "저장 중에 고친 질문")
            viewModel.clearItem(firstQuestion)
            MemoSection.entries.forEach(viewModel::addItem)
            viewModel.changeVitals { it.withSystolic("140") }

            assertEquals(saving, viewModel.uiState.value)
        }

    @Test
    fun saveWithLeaveDialogOpen_isIgnoredUntilDismissed() =
        runTest {
            val viewModel = savingNeverEndsViewModel()
            viewModel.changeVitals { it.withSystolic("128").withDiastolic("78") }
            viewModel.requestLeave(CheatSheetLeaveTarget.BACK)
            val asking = viewModel.uiState.value
            assertEquals(CheatSheetLeaveTarget.BACK, asking.leaveTarget)

            viewModel.save()
            assertEquals(asking, viewModel.uiState.value)

            viewModel.dismissLeaveDialog()
            viewModel.save()

            assertTrue(viewModel.uiState.value.isSaving)
        }

    // 저장을 처리하는 동안에 머무는 화면
    private fun savingNeverEndsViewModel(): CheatSheetViewModel {
        val slowRepository =
            object : VisitRepository by repository {
                override suspend fun saveVisitMemo(
                    visitId: String,
                    memo: VisitMemo,
                ): ApiResult<Unit> = awaitCancellation()
            }
        return CheatSheetViewModel(
            visitId = SAMPLE_VISIT_ID,
            isWritingAhead = true,
            visitRepository = slowRepository,
            inputDraftSaver = testInputDraftSaver(),
        )
    }

    private companion object {
        const val SAMPLE_VISIT_ID = "sample-visit-1"
    }
}
