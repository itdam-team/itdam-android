package com.itdam.app.feature.visit

import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeVisitRepository
import com.itdam.app.domain.model.VisitSchedule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class VisitConfirmViewModelTest {
    // 앱 기준 시간대로 2026-11-20 14:40, mock 저장소에는 오늘 진료가 없음
    private val timeProvider = FixedTimeProvider(Instant.parse("2026-11-20T05:40:00Z"))
    private val repository = SwitchableVisitRepository(FakeVisitRepository(timeProvider))
    private val viewModel = VisitConfirmViewModel(visitRepository = repository, timeProvider = timeProvider)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private suspend fun addTodayVisit(
        hospital: String,
        time: LocalTime?,
    ) = repository.createVisitSchedule(VisitSchedule(hospitalText = hospital, date = LocalDate(2026, 11, 20), time = time))

    private val askedHospital: String?
        get() = (viewModel.uiState.value as? VisitConfirmUiState.Asking)?.visit?.hospitalName

    @Test
    fun load_asksVisitClosestToNow() =
        runTest {
            addTodayVisit(hospital = "예시안과", time = LocalTime(16, 0))
            addTodayVisit(hospital = "예시내과", time = LocalTime(14, 0))

            viewModel.load()

            assertEquals("예시내과", askedHospital)
        }

    @Test
    fun load_hasNothingToAskWithoutTodayVisit() {
        viewModel.load()

        assertEquals(VisitConfirmUiState.NothingToAsk, viewModel.uiState.value)
    }

    @Test
    fun load_failureHasNothingToAsk() =
        runTest {
            addTodayVisit(hospital = "예시내과", time = LocalTime(14, 0))
            repository.isFailing = true

            viewModel.load()

            assertEquals(VisitConfirmUiState.NothingToAsk, viewModel.uiState.value)
        }

    @Test
    fun load_againAsksByCurrentTime() =
        runTest {
            addTodayVisit(hospital = "예시안과", time = LocalTime(16, 0))
            addTodayVisit(hospital = "예시내과", time = LocalTime(14, 0))
            viewModel.load()
            // 15:30
            timeProvider.instant = Instant.parse("2026-11-20T06:30:00Z")

            viewModel.load()

            assertEquals("예시안과", askedHospital)
        }

    @Test
    fun reset_clearsAskedVisit() =
        runTest {
            addTodayVisit(hospital = "예시내과", time = LocalTime(14, 0))
            viewModel.load()

            viewModel.reset()

            assertEquals(VisitConfirmUiState.Loading, viewModel.uiState.value)
        }
}
