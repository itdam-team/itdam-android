package com.itdam.app.feature.home

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeAccount
import com.itdam.app.data.fake.FakeMedicationCheckRepository
import com.itdam.app.data.fake.FakeMedicationStore
import com.itdam.app.data.fake.FakeSignupRepository
import com.itdam.app.data.fake.FakeVisitRepository
import com.itdam.app.domain.model.DailyMedicationChecks
import com.itdam.app.domain.model.DailyMedicationProgress
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.VisitCard
import com.itdam.app.domain.repository.MedicationCheckRepository
import com.itdam.app.domain.repository.VisitRepository
import com.itdam.app.domain.rule.daysLeft
import com.itdam.app.feature.questionnaire.LoadState
import kotlinx.coroutines.CompletableDeferred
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
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    // 앱 기준 시간대로 2026-12-21 월요일 10:00, 가상 진료는 오늘 +2일과 +16일
    private val timeProvider = FixedTimeProvider(Instant.parse("2026-12-21T01:00:00Z"))
    private val nextMorning = Instant.parse("2026-12-21T23:00:00Z")
    private val newToday = LocalDate(2026, 12, 22)

    // 앱 기준 시간대로 같은 날 12:30 · 22:00, 가상 데이터에는 취침 전에 먹는 약이 없음
    private val lunchReminder = Instant.parse("2026-12-21T03:30:00Z")
    private val bedtimeReminder = Instant.parse("2026-12-21T13:00:00Z")

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(
        repository: MedicationCheckRepository = FakeMedicationCheckRepository(FakeMedicationStore(timeProvider)),
        visitRepository: VisitRepository = FakeVisitRepository(timeProvider),
    ) = HomeViewModel(
        visitRepository = visitRepository,
        medicationCheckRepository = repository,
        signupRepository = FakeSignupRepository(FakeAccount()),
        timeProvider = timeProvider,
    )

    @Test
    fun openDate_showsThatWeekAndMedications() {
        val viewModel = viewModel()

        viewModel.openDate(LocalDate(2026, 12, 9))

        val state = viewModel.uiState.value
        assertEquals(LocalDate(2026, 12, 6), state.weekStart)
        assertEquals(LocalDate(2026, 12, 9), state.selectedDate)
        assertEquals(LocalDate(2026, 12, 9), state.dailyChecks?.date)
    }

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

    @Test
    fun calendarFailure_keepsMedicationAndRetriesCalendarOnly() {
        val checks = FakeMedicationCheckRepository(FakeMedicationStore(timeProvider))
        var failing = false
        val repository =
            object : MedicationCheckRepository by checks {
                override suspend fun getProgress(
                    from: LocalDate,
                    to: LocalDate,
                ): ApiResult<List<DailyMedicationProgress>> =
                    if (failing) ApiResult.NetworkError(IllegalStateException()) else checks.getProgress(from, to)
            }
        val viewModel = viewModel(repository)
        failing = true

        viewModel.moveWeek(1)

        assertTrue(viewModel.uiState.value.isCalendarLoadFailed)
        assertEquals(LoadState.Loaded, viewModel.uiState.value.medicationLoadState)

        failing = false
        viewModel.retryCalendar()

        assertFalse(viewModel.uiState.value.isCalendarLoadFailed)
        assertTrue(LocalDate(2026, 12, 27) in viewModel.uiState.value.progress)
    }

    @Test
    fun lateFailureOfPreviousDate_isIgnored() {
        val checks = FakeMedicationCheckRepository(FakeMedicationStore(timeProvider))
        val failingDate = LocalDate(2026, 12, 18)
        val gate = CompletableDeferred<Unit>()
        val repository =
            object : MedicationCheckRepository by checks {
                override suspend fun getDailyChecks(date: LocalDate): ApiResult<DailyMedicationChecks> {
                    if (date != failingDate) return checks.getDailyChecks(date)
                    gate.await()
                    return ApiResult.NetworkError(IllegalStateException())
                }
            }
        val viewModel = viewModel(repository)

        viewModel.selectDate(failingDate)
        viewModel.selectDate(LocalDate(2026, 12, 19))
        gate.complete(Unit)

        assertEquals(LoadState.Loaded, viewModel.uiState.value.medicationLoadState)
        assertEquals(
            LocalDate(2026, 12, 19),
            viewModel.uiState.value.dailyChecks
                ?.date,
        )
    }

    // 고른 날짜의 약 조회만 [failing]이 참인 동안 실패하는 저장소
    private class MedicationFailingRepository(
        private val delegate: MedicationCheckRepository,
    ) : MedicationCheckRepository by delegate {
        var failing = false

        override suspend fun getDailyChecks(date: LocalDate): ApiResult<DailyMedicationChecks> =
            if (failing) ApiResult.NetworkError(IllegalStateException()) else delegate.getDailyChecks(date)
    }

    private fun medicationFailingRepository() =
        MedicationFailingRepository(FakeMedicationCheckRepository(FakeMedicationStore(timeProvider)))

    @Test
    fun dateChangeWithMedicationFailure_showsRetryOnlyInMedicationSection() {
        val repository = medicationFailingRepository()
        val viewModel = viewModel(repository)
        repository.failing = true

        timeProvider.instant = nextMorning
        viewModel.refresh()

        val failed = viewModel.uiState.value
        assertEquals(newToday, failed.selectedDate)
        assertEquals(LoadState.LoadFailed, failed.medicationLoadState)
        assertEquals(LoadState.Loaded, failed.loadState)

        repository.failing = false
        viewModel.retryMedication()

        assertEquals(LoadState.Loaded, viewModel.uiState.value.medicationLoadState)
        assertEquals(
            newToday,
            viewModel.uiState.value.dailyChecks
                ?.date,
        )
    }

    @Test
    fun refreshFailureOnSameDate_keepsLastMedication() {
        val repository = medicationFailingRepository()
        val viewModel = viewModel(repository)
        repository.failing = true

        viewModel.refresh()

        assertEquals(LoadState.Loaded, viewModel.uiState.value.medicationLoadState)
        assertEquals(
            LocalDate(2026, 12, 21),
            viewModel.uiState.value.dailyChecks
                ?.date,
        )
    }

    @Test
    fun firstLoadWithMedicationFailure_showsRetryOnlyInMedicationSection() {
        val repository = medicationFailingRepository().apply { failing = true }

        val viewModel = viewModel(repository)

        assertEquals(LoadState.Loaded, viewModel.uiState.value.loadState)
        assertTrue(
            viewModel.uiState.value.upcomingVisitCards
                .isNotEmpty(),
        )
        assertEquals(LoadState.LoadFailed, viewModel.uiState.value.medicationLoadState)
        assertFalse(viewModel.uiState.value.isCalendarLoadFailed)

        repository.failing = false
        viewModel.retryMedication()

        assertEquals(LoadState.Loaded, viewModel.uiState.value.medicationLoadState)
    }

    @Test
    fun firstLoadWithCalendarFailure_showsRetryOnlyUnderCalendar() {
        val checks = FakeMedicationCheckRepository(FakeMedicationStore(timeProvider))
        val repository =
            object : MedicationCheckRepository by checks {
                override suspend fun getProgress(
                    from: LocalDate,
                    to: LocalDate,
                ): ApiResult<List<DailyMedicationProgress>> = ApiResult.NetworkError(IllegalStateException())
            }

        val state = viewModel(repository).uiState.value

        assertEquals(LoadState.Loaded, state.loadState)
        assertTrue(state.isCalendarLoadFailed)
        assertEquals(LoadState.Loaded, state.medicationLoadState)
    }

    @Test
    fun firstLoadWithVisitFailure_showsRetryForWholeHome() {
        val visits = FakeVisitRepository(timeProvider)
        var failing = true
        val repository =
            object : VisitRepository by visits {
                override suspend fun getUpcomingVisitCards(): ApiResult<List<VisitCard>> =
                    if (failing) ApiResult.NetworkError(IllegalStateException()) else visits.getUpcomingVisitCards()
            }
        val viewModel = viewModel(visitRepository = repository)
        assertEquals(LoadState.LoadFailed, viewModel.uiState.value.loadState)

        failing = false
        viewModel.load()

        assertEquals(LoadState.Loaded, viewModel.uiState.value.loadState)
        assertEquals(LoadState.Loaded, viewModel.uiState.value.medicationLoadState)
    }

    @Test
    fun today_showsOnlyCurrentTimeSlot() {
        val state = viewModel().uiState.value

        assertEquals(listOf(MedicationTimeSlot.MORNING), state.timeSlotSections.map { it.timeSlot })
        assertNull(state.emptyTimeSlot)
    }

    @Test
    fun refreshAfterReminderTime_movesToNextTimeSlot() {
        val viewModel = viewModel()

        timeProvider.instant = lunchReminder
        viewModel.refresh()

        val sections = viewModel.uiState.value.timeSlotSections
        assertEquals(listOf(MedicationTimeSlot.LUNCH), sections.map { it.timeSlot })
    }

    @Test
    fun timeSlotWithoutMedication_showsGuideAndKeepsAsNeeded() {
        timeProvider.instant = bedtimeReminder

        val state = viewModel().uiState.value

        assertTrue(state.timeSlotSections.isEmpty())
        assertEquals(MedicationTimeSlot.BEDTIME, state.emptyTimeSlot)
        assertNotNull(state.asNeededOnlySection)
    }

    @Test
    fun otherDate_showsAllTimeSlotsWithoutGuide() {
        timeProvider.instant = bedtimeReminder
        val viewModel = viewModel()

        viewModel.selectDate(LocalDate(2026, 12, 20))

        val state = viewModel.uiState.value
        assertEquals(
            listOf(MedicationTimeSlot.MORNING, MedicationTimeSlot.LUNCH, MedicationTimeSlot.DINNER),
            state.timeSlotSections.map { it.timeSlot },
        )
        assertNull(state.emptyTimeSlot)
    }

    @Test
    fun noMedicationAtAll_doesNotShowTimeSlotGuide() {
        val repository =
            object : MedicationCheckRepository by FakeMedicationCheckRepository(FakeMedicationStore(timeProvider)) {
                override suspend fun getDailyChecks(date: LocalDate): ApiResult<DailyMedicationChecks> =
                    ApiResult.Success(DailyMedicationChecks(date = date, timeSlots = emptyList()))
            }

        val state = viewModel(repository).uiState.value

        assertTrue(state.hasNoMedication)
        assertNull(state.emptyTimeSlot)
    }
}
