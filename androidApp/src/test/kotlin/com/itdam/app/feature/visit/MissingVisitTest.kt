package com.itdam.app.feature.visit

import com.itdam.app.core.error.ApiError
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeVisitRepository
import com.itdam.app.domain.model.VisitMemo
import com.itdam.app.domain.model.VisitSchedule
import com.itdam.app.domain.model.VisitSummary
import com.itdam.app.domain.repository.VisitRepository
import com.itdam.app.feature.testInputDraftSaver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import kotlin.test.assertTrue
import kotlin.time.Instant

/** 다른 기기에서 이미 삭제된 진료를 열거나 저장할 때 */
@OptIn(ExperimentalCoroutinesApi::class)
class MissingVisitTest {
    // 앱 기준 시간대로 2026-11-20 10:00
    private val timeProvider = FixedTimeProvider(Instant.parse("2026-11-20T01:00:00Z"))
    private val repository = DeletableVisitRepository(FakeVisitRepository(timeProvider))

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private suspend fun createVisit(): String =
        repository.createVisitSchedule(VisitSchedule(hospitalText = "예시내과", date = LocalDate(2026, 12, 1))).getOrNull()!!

    private fun scheduleViewModel(visitId: String) =
        VisitScheduleInputViewModel(
            editingVisitId = visitId,
            visitRepository = repository,
            timeProvider = timeProvider,
            inputDraftSaver = testInputDraftSaver(),
        )

    private fun cheatSheetViewModel(visitId: String) =
        CheatSheetViewModel(visitId = visitId, isWritingAhead = true, visitRepository = repository, inputDraftSaver = testInputDraftSaver())

    private fun summaryViewModel(visitId: String) =
        VisitSummaryViewModel(
            visitId = visitId,
            visitRepository = repository,
            timeProvider = timeProvider,
            inputDraftSaver = testInputDraftSaver(),
        )

    @Test
    fun openingDeletedVisit_showsDialogInsteadOfRetry() =
        runTest {
            val id = createVisit()
            repository.isDeleted = true

            val schedule = scheduleViewModel(id)
            val cheatSheet = cheatSheetViewModel(id)
            val summary = summaryViewModel(id)

            assertTrue(schedule.uiState.value.isMissingDialogOpen)
            assertFalse(schedule.uiState.value.isLoadFailed)
            assertTrue(cheatSheet.uiState.value.isMissingDialogOpen)
            assertFalse(cheatSheet.uiState.value.isLoadFailed)
            assertTrue(summary.uiState.value.isMissingDialogOpen)
            assertFalse(summary.uiState.value.isLoadFailed)

            schedule.dismissMissingDialog()
            cheatSheet.dismissMissingDialog()
            summary.dismissMissingDialog()

            assertFalse(schedule.uiState.value.isMissingDialogOpen)
            assertFalse(cheatSheet.uiState.value.isMissingDialogOpen)
            assertFalse(summary.uiState.value.isMissingDialogOpen)
        }

    @Test
    fun savingDeletedVisit_showsDialogWithoutFailureToast() =
        runTest(UnconfinedTestDispatcher()) {
            val id = createVisit()
            val schedule = scheduleViewModel(id)
            val cheatSheet = cheatSheetViewModel(id)
            val summary = summaryViewModel(id)
            val events = mutableListOf<Any>()
            backgroundScope.launch { schedule.events.toList(events) }
            backgroundScope.launch { cheatSheet.events.toList(events) }
            backgroundScope.launch { summary.events.toList(events) }
            repository.isDeleted = true

            schedule.save()
            cheatSheet.save()
            summary.requestSave()

            assertTrue(schedule.uiState.value.isMissingDialogOpen)
            assertTrue(cheatSheet.uiState.value.isMissingDialogOpen)
            assertTrue(summary.uiState.value.isMissingDialogOpen)
            assertEquals(emptyList(), events)
        }
}

/** [isDeleted]이면 진료의 조회와 저장을 서버처럼 없음으로 거절하는 저장소 */
private class DeletableVisitRepository(
    private val delegate: VisitRepository,
) : VisitRepository by delegate {
    var isDeleted = false

    override suspend fun getVisitSchedule(visitId: String): ApiResult<VisitSchedule> = missing() ?: delegate.getVisitSchedule(visitId)

    override suspend fun updateVisitSchedule(
        visitId: String,
        schedule: VisitSchedule,
    ): ApiResult<Unit> = missing() ?: delegate.updateVisitSchedule(visitId, schedule)

    override suspend fun getVisitMemo(visitId: String): ApiResult<VisitMemo> = missing() ?: delegate.getVisitMemo(visitId)

    override suspend fun saveVisitMemo(
        visitId: String,
        memo: VisitMemo,
    ): ApiResult<Unit> = missing() ?: delegate.saveVisitMemo(visitId, memo)

    override suspend fun getVisitSummary(visitId: String): ApiResult<VisitSummary> = missing() ?: delegate.getVisitSummary(visitId)

    override suspend fun saveVisitSummary(
        visitId: String,
        summary: VisitSummary,
    ): ApiResult<Unit> = missing() ?: delegate.saveVisitSummary(visitId, summary)

    private fun missing(): ApiResult<Nothing>? =
        if (isDeleted) ApiResult.ServerError(ApiError(ApiError.NOT_FOUND, ""), httpStatus = 404) else null
}
