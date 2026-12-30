package com.itdam.app.feature.visit

import com.itdam.app.core.error.ApiError
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.core.time.today
import com.itdam.app.data.fake.FakeVisitRepository
import com.itdam.app.domain.model.NextVisitAnswer
import com.itdam.app.domain.model.VisitSchedule
import com.itdam.app.domain.model.VisitSummary
import com.itdam.app.domain.repository.VisitRepository
import com.itdam.app.feature.testInputDraftSaver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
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

/** 오늘을 고른 뒤 자정을 넘겨 저장할 때 */
@OptIn(ExperimentalCoroutinesApi::class)
class PastVisitDateTest {
    // 앱 기준 시간대로 2026-11-20 23:50
    private val timeProvider = FixedTimeProvider(Instant.parse("2026-11-20T14:50:00Z"))
    private val repository = DateCheckingRepository(FakeVisitRepository(timeProvider), timeProvider)
    private val today = LocalDate(2026, 11, 20)
    private val tomorrow = LocalDate(2026, 11, 21)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun passMidnight() {
        timeProvider.instant = Instant.parse("2026-11-20T15:10:00Z")
    }

    @Test
    fun visitDate_isClearedAndCanBeChosenAgain() =
        runTest {
            val viewModel =
                VisitScheduleInputViewModel(
                    editingVisitId = null,
                    visitRepository = repository,
                    timeProvider = timeProvider,
                    inputDraftSaver = testInputDraftSaver(),
                )
            viewModel.changeHospitalText("예시내과")
            viewModel.selectDate(today)
            passMidnight()

            viewModel.save()

            assertEquals(VisitScheduleInputEvent.DatePassed, viewModel.events.first())
            assertNull(viewModel.uiState.value.date)
            assertEquals(tomorrow, viewModel.uiState.value.today)
            assertEquals("예시내과", viewModel.uiState.value.hospitalText)
            assertFalse(viewModel.uiState.value.isSaving)

            viewModel.selectDate(tomorrow)
            viewModel.save()
            val created = viewModel.events.first() as VisitScheduleInputEvent.Created
            assertTrue(created.isToday)
        }

    @Test
    fun nextVisitDate_isClearedAndCanBeChosenAgain() =
        runTest {
            val id = repository.createVisitSchedule(VisitSchedule(hospitalText = "예시내과", date = today)).getOrNull()!!
            val viewModel =
                VisitSummaryViewModel(
                    visitId = id,
                    visitRepository = repository,
                    timeProvider = timeProvider,
                    inputDraftSaver = testInputDraftSaver(),
                )
            viewModel.toggleNextVisit(NextVisitAnswer.SCHEDULED)
            viewModel.selectNextVisitDate(today)
            passMidnight()

            viewModel.requestSave()

            assertEquals(VisitSummaryEvent.NextVisitDatePassed, viewModel.events.first())
            assertNull(viewModel.uiState.value.nextVisitDate)
            assertEquals(NextVisitAnswer.SCHEDULED, viewModel.uiState.value.nextVisit)
            assertEquals(tomorrow, viewModel.uiState.value.today)

            viewModel.selectNextVisitDate(tomorrow)
            viewModel.requestSave()
            assertEquals(VisitSummaryEvent.Saved, viewModel.events.first())
        }
}

/** 서버처럼 오늘보다 지난 날짜를 거절하는 저장소 */
private class DateCheckingRepository(
    private val delegate: VisitRepository,
    private val timeProvider: FixedTimeProvider,
) : VisitRepository by delegate {
    override suspend fun createVisitSchedule(schedule: VisitSchedule): ApiResult<String> =
        rejection(schedule.date) ?: delegate.createVisitSchedule(schedule)

    override suspend fun saveVisitSummary(
        visitId: String,
        summary: VisitSummary,
    ): ApiResult<Unit> = rejection(summary.nextVisitDate) ?: delegate.saveVisitSummary(visitId, summary)

    private fun rejection(date: LocalDate?): ApiResult<Nothing>? =
        if (date != null && date < timeProvider.today()) {
            ApiResult.ServerError(ApiError(ApiError.PAST_DATE, ""), httpStatus = 400)
        } else {
            null
        }
}
