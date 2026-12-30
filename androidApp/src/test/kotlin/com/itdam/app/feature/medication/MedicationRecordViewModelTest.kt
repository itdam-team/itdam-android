package com.itdam.app.feature.medication

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeMedicationCheckRepository
import com.itdam.app.data.fake.FakeMedicationStore
import com.itdam.app.data.fake.FakeVisitRepository
import com.itdam.app.domain.model.DailyMedicationChecks
import com.itdam.app.domain.model.DailyMedicationProgress
import com.itdam.app.domain.model.MedicationCheckKey
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.TimeSlotMedications
import com.itdam.app.domain.repository.MedicationCheckRepository
import com.itdam.app.domain.rule.AsNeededAnswer
import com.itdam.app.domain.rule.isChecked
import com.itdam.app.feature.questionnaire.LoadState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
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
class MedicationRecordViewModelTest {
    // 앱 기준 시간대로 2026-12-21 월요일 10:00
    private val timeProvider = FixedTimeProvider(Instant.parse("2026-12-21T01:00:00Z"))
    private val today = LocalDate(2026, 12, 21)
    private val checkRepository = FakeMedicationCheckRepository(FakeMedicationStore(timeProvider))
    private val visitRepository = FakeVisitRepository(timeProvider)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(repository: MedicationCheckRepository = checkRepository) =
        MedicationRecordViewModel(
            medicationCheckRepository = repository,
            medicationCheckSaver = MedicationCheckSaver(repository, CoroutineScope(UnconfinedTestDispatcher())),
            visitRepository = visitRepository,
            timeProvider = timeProvider,
        )

    private val MedicationRecordViewModel.state: MedicationRecordUiState
        get() = uiState.value

    // 가상 데이터의 아침, 감기약(약 둘)과 필요할 때 먹는 약이 든 고혈압약
    private val MedicationRecordViewModel.morning: TimeSlotMedications
        get() = state.timeSlotSections.first { it.timeSlot == MedicationTimeSlot.MORNING }

    @Test
    fun open_showsTodayInWeekStrip() {
        val state = viewModel().state

        assertEquals(LoadState.Loaded, state.loadState)
        assertEquals(today, state.selectedDate)
        assertNull(state.expandedMonth)
        assertEquals(LocalDate(2026, 12, 20), state.weekDates.first())
        assertEquals(state.weekDates.toSet(), state.progress.keys)
        assertEquals(setOf(LocalDate(2026, 12, 23)), state.visitDays)
    }

    @Test
    fun expandCalendar_loadsWholeMonthWithNeighborDates() {
        val viewModel = viewModel()

        viewModel.toggleCalendar()

        val state = viewModel.state
        assertEquals(YearMonth(2026, 12), state.expandedMonth)
        assertTrue(LocalDate(2026, 11, 29) in state.progress)
        assertTrue(LocalDate(2027, 1, 2) in state.progress)
        assertEquals(today, state.selectedDate)
    }

    @Test
    fun moveMonth_keepsSelectedDateAndChecks() {
        val viewModel = viewModel()
        viewModel.toggleCalendar()
        val checks = viewModel.state.dailyChecks

        viewModel.moveMonth(1)

        val state = viewModel.state
        assertEquals(YearMonth(2027, 1), state.expandedMonth)
        assertEquals(today, state.selectedDate)
        assertEquals(checks, state.dailyChecks)
        assertTrue(LocalDate(2027, 1, 6) in state.visitDays)
    }

    @Test
    fun selectNeighborMonthDate_movesMonthAndKeepsCalendarOpen() {
        val viewModel = viewModel()
        viewModel.toggleCalendar()

        viewModel.selectDate(LocalDate(2026, 11, 30))

        val state = viewModel.state
        assertEquals(LocalDate(2026, 11, 30), state.selectedDate)
        assertEquals(YearMonth(2026, 11), state.expandedMonth)
        assertEquals(LocalDate(2026, 11, 30), state.dailyChecks?.date)
    }

    @Test
    fun collapseCalendar_showsWeekOfSelectedDate() {
        val viewModel = viewModel()
        viewModel.toggleCalendar()
        viewModel.selectDate(LocalDate(2026, 12, 9))

        viewModel.toggleCalendar()

        val state = viewModel.state
        assertNull(state.expandedMonth)
        assertEquals(LocalDate(2026, 12, 6), state.weekStart)
        assertEquals(LocalDate(2026, 12, 9), state.selectedDate)
    }

    @Test
    fun goToToday_returnsFromOtherMonth() {
        val viewModel = viewModel()
        viewModel.toggleCalendar()
        viewModel.moveMonth(-1)
        viewModel.selectDate(LocalDate(2026, 11, 10))

        viewModel.goToToday()

        val state = viewModel.state
        assertFalse(state.showsSelectedDate)
        assertEquals(YearMonth(2026, 12), state.expandedMonth)
        assertEquals(today, state.dailyChecks?.date)
    }

    @Test
    fun checkBundle_updatesChecksAndRing() {
        val viewModel = viewModel()
        val checkedBefore = assertNotNull(viewModel.state.progress[today]).checkedCount

        viewModel.onBundleTap(MedicationTimeSlot.MORNING, viewModel.morning.bundles.first())

        assertTrue(
            viewModel.morning.bundles
                .first()
                .isChecked,
        )
        assertEquals(checkedBefore + 2, viewModel.state.progress[today]?.checkedCount)
        assertTrue(viewModel.state.pendingChecks.isEmpty())
    }

    @Test
    fun checkTimeSlot_asksAsNeededMedicationThenSavesAnswer() {
        val viewModel = viewModel()

        viewModel.onTimeSlotTap(viewModel.morning)
        assertNotNull(viewModel.state.currentConfirmation)
        viewModel.answerConfirmation(AsNeededAnswer.NOT_TAKEN)

        assertNull(viewModel.state.currentConfirmation)
        assertTrue(viewModel.morning.isChecked)
        val asNeeded =
            viewModel.morning.bundles
                .flatMap { it.medications }
                .single { it.isAsNeeded }
        assertFalse(asNeeded.isChecked)
    }

    @Test
    fun futureDate_isReadOnly() {
        val viewModel = viewModel()
        viewModel.selectDate(LocalDate(2026, 12, 22))

        viewModel.onBundleTap(MedicationTimeSlot.MORNING, viewModel.morning.bundles.first())

        assertFalse(viewModel.state.canEditChecks)
        assertFalse(
            viewModel.morning.bundles
                .first()
                .isChecked,
        )
    }

    @Test
    fun lateResponseOfPreviousDate_isIgnored() {
        val lateDate = LocalDate(2026, 12, 18)
        val laterDate = LocalDate(2026, 12, 19)
        val gate = CompletableDeferred<Unit>()
        val slowRepository =
            object : MedicationCheckRepository by checkRepository {
                override suspend fun getDailyChecks(date: LocalDate): ApiResult<DailyMedicationChecks> {
                    if (date == lateDate) gate.await()
                    return checkRepository.getDailyChecks(date)
                }
            }
        val viewModel = viewModel(slowRepository)

        viewModel.selectDate(lateDate)
        viewModel.selectDate(laterDate)
        gate.complete(Unit)

        assertEquals(laterDate, viewModel.state.dailyChecks?.date)
    }

    @Test
    fun dayBeforeAnyMedication_isDistinguishedFromNoRegistration() {
        val viewModel = viewModel()
        assertFalse(viewModel.state.hasOnlyOtherDayMedication)

        // 가상 약봉투가 모두 시작하기 전
        viewModel.selectDate(LocalDate(2026, 10, 1))

        assertTrue(viewModel.state.hasNoMedication)
        assertTrue(viewModel.state.hasOnlyOtherDayMedication)
    }

    @Test
    fun loadFailure_canRetry() {
        var isFailing = true
        val flakyRepository =
            object : MedicationCheckRepository by checkRepository {
                override suspend fun getDailyChecks(date: LocalDate): ApiResult<DailyMedicationChecks> =
                    if (isFailing) ApiResult.NetworkError(IllegalStateException()) else checkRepository.getDailyChecks(date)
            }
        val viewModel = viewModel(flakyRepository)
        assertEquals(LoadState.LoadFailed, viewModel.state.loadState)

        isFailing = false
        viewModel.load()

        assertEquals(LoadState.Loaded, viewModel.state.loadState)
    }

    @Test
    fun dateChange_movesTodayViewToNewToday() {
        val viewModel = viewModel()
        viewModel.toggleCalendar()

        // 다음 날 아침 8시에 돌아옴
        timeProvider.instant = Instant.parse("2026-12-21T23:00:00Z")
        viewModel.refresh()

        val state = viewModel.state
        val newToday = LocalDate(2026, 12, 22)
        assertEquals(newToday, state.today)
        assertEquals(newToday, state.selectedDate)
        assertEquals(newToday, state.dailyChecks?.date)
        assertEquals(YearMonth(2026, 12), state.expandedMonth)
        assertTrue(state.canEditChecks)
    }

    @Test
    fun dateChange_keepsOtherDateView() {
        val viewModel = viewModel()
        val otherDate = LocalDate(2026, 12, 15)
        viewModel.selectDate(otherDate)

        timeProvider.instant = Instant.parse("2026-12-21T23:00:00Z")
        viewModel.refresh()

        val state = viewModel.state
        assertEquals(LocalDate(2026, 12, 22), state.today)
        assertEquals(otherDate, state.selectedDate)
        assertEquals(otherDate, state.dailyChecks?.date)
    }

    @Test
    fun dateChange_movesNewWeekStripToNewToday() {
        // 토요일에 보고 일요일에 돌아오면 다음 주 띠가 보임
        timeProvider.instant = Instant.parse("2026-12-26T01:00:00Z")
        val viewModel = viewModel()

        timeProvider.instant = Instant.parse("2026-12-26T23:00:00Z")
        viewModel.refresh()

        assertEquals(LocalDate(2026, 12, 27), viewModel.state.weekStart)
        assertEquals(LocalDate(2026, 12, 27), viewModel.state.selectedDate)
    }

    // 기간 조회만 [failing]이 참인 동안 실패하는 저장소
    private class CalendarFailingRepository(
        private val delegate: MedicationCheckRepository,
    ) : MedicationCheckRepository by delegate {
        var failing = false
        var gate: CompletableDeferred<Unit>? = null

        override suspend fun getProgress(
            from: LocalDate,
            to: LocalDate,
        ): ApiResult<List<DailyMedicationProgress>> {
            val failsNow = failing
            gate?.await()
            return if (failsNow) ApiResult.NetworkError(IllegalStateException()) else delegate.getProgress(from, to)
        }
    }

    @Test
    fun calendarFailure_keepsRecordAndRetriesCalendarOnly() {
        val repository = CalendarFailingRepository(checkRepository)
        val viewModel = viewModel(repository)
        repository.failing = true

        viewModel.moveWeek(1)

        assertTrue(viewModel.state.isCalendarLoadFailed)
        assertEquals(LoadState.Loaded, viewModel.state.loadState)
        assertEquals(today, viewModel.state.dailyChecks?.date)

        repository.failing = false
        viewModel.retryCalendar()

        assertFalse(viewModel.state.isCalendarLoadFailed)
        assertTrue(LocalDate(2026, 12, 27) in viewModel.state.progress)
    }

    @Test
    fun lateCalendarFailureOfHiddenRange_isIgnored() {
        val repository = CalendarFailingRepository(checkRepository)
        val viewModel = viewModel(repository)
        val gate = CompletableDeferred<Unit>()
        repository.failing = true
        repository.gate = gate
        viewModel.moveWeek(1)

        repository.failing = false
        repository.gate = null
        viewModel.moveWeek(-1)
        gate.complete(Unit)

        assertFalse(viewModel.state.isCalendarLoadFailed)
        assertEquals(LoadState.Loaded, viewModel.state.loadState)
    }

    @Test
    fun selectNeighborMonthDate_withCalendarFailure_showsRecordAndRetry() {
        val repository = CalendarFailingRepository(checkRepository)
        val viewModel = viewModel(repository)
        viewModel.toggleCalendar()
        repository.failing = true

        viewModel.selectDate(LocalDate(2026, 11, 30))

        val state = viewModel.state
        assertTrue(state.isCalendarLoadFailed)
        assertEquals(LoadState.Loaded, state.loadState)
        assertEquals(LocalDate(2026, 11, 30), state.dailyChecks?.date)
    }

    @Test
    fun todayHiddenByMovingWeekOrMonth_showsSelectedDate() {
        val viewModel = viewModel()
        assertFalse(viewModel.state.showsSelectedDate)

        viewModel.moveWeek(1)
        assertTrue(viewModel.state.showsSelectedDate)

        viewModel.toggleCalendar()
        assertFalse(viewModel.state.showsSelectedDate)

        viewModel.moveMonth(1)
        assertTrue(viewModel.state.showsSelectedDate)
    }

    @Test
    fun goToToday_hidesSelectedDateAgain() {
        val viewModel = viewModel()
        viewModel.moveWeek(-2)

        viewModel.goToToday()

        assertFalse(viewModel.state.showsSelectedDate)
        assertEquals(LocalDate(2026, 12, 20), viewModel.state.weekStart)
    }

    // 고른 날짜의 기록 조회만 [failing]이 참인 동안 실패하는 저장소
    private class RecordFailingRepository(
        private val delegate: MedicationCheckRepository,
    ) : MedicationCheckRepository by delegate {
        var failing = false

        override suspend fun getDailyChecks(date: LocalDate): ApiResult<DailyMedicationChecks> =
            if (failing) ApiResult.NetworkError(IllegalStateException()) else delegate.getDailyChecks(date)
    }

    @Test
    fun dateChangeWithRecordFailure_showsRetryForNewToday() {
        val repository = RecordFailingRepository(checkRepository)
        val viewModel = viewModel(repository)
        repository.failing = true

        timeProvider.instant = Instant.parse("2026-12-21T23:00:00Z")
        viewModel.refresh()

        assertEquals(LocalDate(2026, 12, 22), viewModel.state.selectedDate)
        assertEquals(LoadState.LoadFailed, viewModel.state.loadState)

        repository.failing = false
        viewModel.load()

        assertEquals(LoadState.Loaded, viewModel.state.loadState)
        assertEquals(LocalDate(2026, 12, 22), viewModel.state.dailyChecks?.date)
    }

    @Test
    fun refreshFailureOnSameDate_keepsLastRecord() {
        val repository = RecordFailingRepository(checkRepository)
        val viewModel = viewModel(repository)
        repository.failing = true

        viewModel.refresh()

        assertEquals(LoadState.Loaded, viewModel.state.loadState)
        assertEquals(today, viewModel.state.dailyChecks?.date)
    }

    /**
     * 요청한 때의 값을 응답으로 보내고, 게이트가 있으면 열릴 때까지 응답이나 저장을 늦추는 저장소
     * 게이트는 요청할 때 읽으므로 뒤이은 요청은 게이트를 비워 바로 응답받음
     */
    private class SlowCheckRepository(
        private val delegate: MedicationCheckRepository,
    ) : MedicationCheckRepository by delegate {
        var loadGate: CompletableDeferred<Unit>? = null
        var saveGate: CompletableDeferred<Unit>? = null
        var isSaveFailing = false
        var isProgressFailing = false

        override suspend fun getDailyChecks(date: LocalDate): ApiResult<DailyMedicationChecks> {
            val gate = loadGate
            val result = delegate.getDailyChecks(date)
            gate?.await()
            return result
        }

        override suspend fun getProgress(
            from: LocalDate,
            to: LocalDate,
        ): ApiResult<List<DailyMedicationProgress>> {
            if (isProgressFailing) return ApiResult.NetworkError(IllegalStateException())
            val gate = loadGate
            val result = delegate.getProgress(from, to)
            gate?.await()
            return result
        }

        override suspend fun setChecked(
            date: LocalDate,
            keys: List<MedicationCheckKey>,
            checked: Boolean,
        ): ApiResult<DailyMedicationChecks> {
            saveGate?.await()
            return if (isSaveFailing) ApiResult.NetworkError(IllegalStateException()) else delegate.setChecked(date, keys, checked)
        }
    }

    private val MedicationRecordViewModel.isColdChecked: Boolean
        get() = morning.bundles.first().isChecked

    private fun MedicationRecordViewModel.checkCold() = onBundleTap(MedicationTimeSlot.MORNING, morning.bundles.first())

    @Test
    fun checkDuringRefresh_isNotRevertedByLateResult() {
        val repository = SlowCheckRepository(checkRepository)
        val viewModel = viewModel(repository)
        val gate = CompletableDeferred<Unit>()
        repository.loadGate = gate
        viewModel.refresh()

        // 앞의 조회가 끝나기 전에 체크
        repository.loadGate = null
        viewModel.checkCold()
        val ring = viewModel.state.progress[today]
        assertTrue(viewModel.isColdChecked)
        gate.complete(Unit)

        assertTrue(viewModel.isColdChecked)
        assertEquals(ring, viewModel.state.progress[today])
        assertTrue(viewModel.state.pendingChecks.isEmpty())
    }

    @Test
    fun refreshDuringSave_showsSavedCheck() {
        val repository = SlowCheckRepository(checkRepository)
        val viewModel = viewModel(repository)
        val saveGate = CompletableDeferred<Unit>()
        val loadGate = CompletableDeferred<Unit>()
        repository.saveGate = saveGate
        viewModel.checkCold()

        // 저장이 끝나기 전의 값을 읽은 조회가 저장 뒤에 도착
        repository.loadGate = loadGate
        viewModel.refresh()
        repository.loadGate = null
        saveGate.complete(Unit)
        loadGate.complete(Unit)

        assertTrue(viewModel.isColdChecked)
        assertTrue(viewModel.state.pendingChecks.isEmpty())
    }

    @Test
    fun check_isShownBeforeSaveAndRevertedOnFailure() {
        val repository = SlowCheckRepository(checkRepository)
        val viewModel = viewModel(repository)
        val saveGate = CompletableDeferred<Unit>()
        repository.saveGate = saveGate
        val ringBefore = assertNotNull(viewModel.state.progress[today]).checkedCount

        viewModel.checkCold()
        assertTrue(viewModel.isColdChecked)
        assertEquals(ringBefore + 2, viewModel.state.progress[today]?.checkedCount)
        // 저장하는 동안에도 이어서 누를 수 있음
        assertTrue(viewModel.state.canEditChecks)

        repository.isSaveFailing = true
        saveGate.complete(Unit)
        assertFalse(viewModel.isColdChecked)
        assertEquals(ringBefore, viewModel.state.progress[today]?.checkedCount)
        assertTrue(viewModel.state.pendingChecks.isEmpty())
    }

    @Test
    fun severalTapsDuringSave_areAllKept() {
        val repository = SlowCheckRepository(checkRepository)
        val viewModel = viewModel(repository)
        val saveGate = CompletableDeferred<Unit>()
        repository.saveGate = saveGate

        // 체크했다가 풀고 다시 체크
        repeat(3) { viewModel.checkCold() }
        assertTrue(viewModel.isColdChecked)
        saveGate.complete(Unit)

        assertTrue(viewModel.isColdChecked)
        assertTrue(viewModel.state.pendingChecks.isEmpty())
    }

    @Test
    fun ringOfLeftDate_followsPendingCheckUntilSaved() {
        val repository = SlowCheckRepository(checkRepository)
        val viewModel = viewModel(repository)
        val ringBefore = assertNotNull(viewModel.state.progress[today]).checkedCount
        val saveGate = CompletableDeferred<Unit>()
        repository.saveGate = saveGate
        viewModel.checkCold()

        viewModel.selectDate(LocalDate(2026, 12, 23))
        assertEquals(ringBefore + 2, viewModel.state.progress[today]?.checkedCount)

        saveGate.complete(Unit)
        assertEquals(ringBefore + 2, viewModel.state.progress[today]?.checkedCount)
        assertTrue(viewModel.state.leftChecks.isEmpty())
    }

    @Test
    fun ringOfLeftDate_isRevertedWhenSaveAndReloadFail() {
        val repository = SlowCheckRepository(checkRepository)
        val viewModel = viewModel(repository)
        val ringBefore = assertNotNull(viewModel.state.progress[today]).checkedCount
        val saveGate = CompletableDeferred<Unit>()
        repository.saveGate = saveGate
        viewModel.checkCold()
        viewModel.selectDate(LocalDate(2026, 12, 23))

        // 연결이 끊겨 달력도 다시 조회하지 못함
        repository.isSaveFailing = true
        repository.isProgressFailing = true
        saveGate.complete(Unit)

        assertEquals(ringBefore, viewModel.state.progress[today]?.checkedCount)
    }

    @Test
    fun selectOtherDateDuringSave_showsThatDate() {
        val repository = SlowCheckRepository(checkRepository)
        val viewModel = viewModel(repository)
        val otherDate = LocalDate(2026, 12, 18)
        val saveGate = CompletableDeferred<Unit>()
        val loadGate = CompletableDeferred<Unit>()
        repository.saveGate = saveGate
        viewModel.checkCold()

        // 다른 날짜의 기록이 오기 전에 저장이 끝남
        repository.loadGate = loadGate
        viewModel.selectDate(otherDate)
        repository.loadGate = null
        saveGate.complete(Unit)
        loadGate.complete(Unit)

        assertEquals(LoadState.Loaded, viewModel.state.loadState)
        assertEquals(otherDate, viewModel.state.dailyChecks?.date)
    }
}
