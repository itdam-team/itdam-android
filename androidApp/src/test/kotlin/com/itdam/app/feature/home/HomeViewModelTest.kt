package com.itdam.app.feature.home

import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeAccount
import com.itdam.app.data.fake.FakeMedicationCheckRepository
import com.itdam.app.data.fake.FakeSignupRepository
import com.itdam.app.data.fake.FakeVisitRepository
import com.itdam.app.domain.rule.daysLeft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    // 앱 기준 시간대로 2026-12-21 월요일 10:00, 가상 진료는 오늘 +2일과 +16일
    private val timeProvider = FixedTimeProvider(Instant.parse("2026-12-21T01:00:00Z"))
    private val nextMorning = Instant.parse("2026-12-21T23:00:00Z")
    private val newToday = LocalDate(2026, 12, 22)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() =
        HomeViewModel(
            visitRepository = FakeVisitRepository(timeProvider),
            medicationCheckRepository = FakeMedicationCheckRepository(timeProvider),
            signupRepository = FakeSignupRepository(FakeAccount()),
            timeProvider = timeProvider,
        )

    @Test
    fun dateChange_movesTodayViewAndVisitCardsToNewToday() {
        val viewModel = viewModel()
        val nearestVisit =
            viewModel.uiState.value.upcomingVisitCards
                .first()
        assertEquals(2, nearestVisit.daysLeft(viewModel.uiState.value.today))

        timeProvider.instant = nextMorning
        viewModel.refresh()

        val state = viewModel.uiState.value
        assertEquals(newToday, state.today)
        assertEquals(newToday, state.selectedDate)
        assertEquals(newToday, state.dailyChecks?.date)
        assertEquals(1, state.upcomingVisitCards.first().daysLeft(state.today))
    }

    @Test
    fun dateChange_keepsOtherDateView() {
        val viewModel = viewModel()
        val otherDate = LocalDate(2026, 12, 18)
        viewModel.selectDate(otherDate)

        timeProvider.instant = nextMorning
        viewModel.refresh()

        val state = viewModel.uiState.value
        assertEquals(newToday, state.today)
        assertEquals(otherDate, state.selectedDate)
        assertEquals(otherDate, state.dailyChecks?.date)
    }
}
