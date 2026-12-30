package com.itdam.app.feature.medication

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.today
import com.itdam.app.domain.model.MedicationCheckChange
import com.itdam.app.domain.model.MedicationCheckKey
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.ScheduledBundle
import com.itdam.app.domain.model.ScheduledMedication
import com.itdam.app.domain.model.TimeSlotMedications
import com.itdam.app.domain.repository.MedicationCheckRepository
import com.itdam.app.domain.repository.VisitRepository
import com.itdam.app.domain.rule.AsNeededAnswer
import com.itdam.app.domain.rule.CheckPlan
import com.itdam.app.domain.rule.DAYS_IN_WEEK
import com.itdam.app.domain.rule.checkKey
import com.itdam.app.domain.rule.monthToExpand
import com.itdam.app.domain.rule.planBundleTap
import com.itdam.app.domain.rule.planTimeSlotTap
import com.itdam.app.domain.rule.weekStartOf
import com.itdam.app.domain.rule.weekToCollapse
import com.itdam.app.feature.questionnaire.LoadState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.datetime.yearMonth

/** 04-01 복약 기록, 주 · 달 넘기기와 달력 펼치기, 고른 날짜의 복약 체크 조회와 저장, 02-03 팝업 차례 관리 */
internal class MedicationRecordViewModel(
    private val medicationCheckRepository: MedicationCheckRepository,
    private val medicationCheckSaver: MedicationCheckSaver,
    private val visitRepository: VisitRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {
    private val mutableUiState =
        MutableStateFlow(
            timeProvider.today().let { today ->
                MedicationRecordUiState(today = today, weekStart = weekStartOf(today), selectedDate = today)
            },
        )
    val uiState: StateFlow<MedicationRecordUiState> = mutableUiState.asStateFlow()

    /** 체크를 저장하지 못함, 「저장하지 못했어요」 토스트 */
    val saveFailures: Flow<Unit> = medicationCheckSaver.failures

    private val checksOrder = LoadOrder()
    private val calendarOrder = LoadOrder()

    init {
        viewModelScope.launch { medicationCheckSaver.events.collect(::onSaveEvent) }
        load()
    }

    /**
     * 보이는 기간의 진행도 · 진료 있는 날과 고른 날짜의 체크 조회
     * 기록을 불러오지 못하면 기록 자리에, 달력만 불러오지 못하면 달력 아래에 다시 시도 표시
     */
    fun load() {
        syncToday()
        mutableUiState.update { it.copy(loadState = LoadState.Loading) }
        val date = mutableUiState.value.selectedDate
        viewModelScope.launch { fetchVisibleDates() }
        viewModelScope.launch { fetchDailyChecks(date) }
    }

    /** 달력 아래의 [다시 시도], 보이는 기간의 고리와 진료 있는 날만 다시 조회 */
    fun retryCalendar() {
        viewModelScope.launch { fetchVisibleDates() }
    }

    /**
     * 다른 화면에서 돌아올 때 불러오는 표시 없이 다시 조회, 실패하면 마지막으로 불러온 내용 유지
     * 그사이 날짜가 바뀌었으면 오늘을 다시 읽고, 오늘을 보고 있었으면 새 오늘로 옮김
     * 새 오늘로 옮기면 유지할 기록이 없으므로 실패하면 다시 시도 표시
     */
    fun refresh() {
        // 새 오늘로 옮기면 불러오는 중으로 바뀌므로 옮기기 전에 처음 불러오기를 마쳤는지 봄
        if (mutableUiState.value.loadState != LoadState.Loaded) return
        syncToday()
        val date = mutableUiState.value.selectedDate
        viewModelScope.launch { fetchVisibleDates() }
        viewModelScope.launch { fetchDailyChecks(date) }
    }

    /** 날짜를 누르면 그날 기록으로 바뀜, 펼친 달력에서 흐린 앞뒤 달 날짜를 누르면 달도 넘김 */
    fun selectDate(date: LocalDate) {
        val state = mutableUiState.value
        if (state.expandedMonth != null) showDates { it.copy(expandedMonth = date.yearMonth) }
        if (date == state.selectedDate) return
        mutableUiState.update {
            it.copy(
                selectedDate = date,
                loadedChecks = null,
                leftChecks = it.keptLeftChecks(),
                expandedBundleKeys = emptySet(),
                loadState = LoadState.Loading,
            )
        }
        viewModelScope.launch { fetchDailyChecks(date) }
    }

    /** [오늘], 오늘이 든 주나 달로 돌아가 오늘 기록을 보임 */
    fun goToToday() {
        val today = mutableUiState.value.today
        showDates { it.copy(weekStart = weekStartOf(today)) }
        selectDate(today)
    }

    /** 주간 띠를 좌우로 밀어 앞뒤 주로 옮김, [weeks]가 음수면 앞 주 */
    fun moveWeek(weeks: Int) {
        showDates { it.copy(weekStart = it.weekStart.plus(weeks * DAYS_IN_WEEK, DateTimeUnit.DAY)) }
    }

    /** 펼친 달력의 ‹ ›, 고른 날짜와 아래 기록은 그대로 두고 달만 넘김, [months]가 음수면 앞 달 */
    fun moveMonth(months: Int) {
        showDates { it.copy(expandedMonth = it.expandedMonth?.plus(months, DateTimeUnit.MONTH)) }
    }

    /** 『달력 열기』 · 『달력 접기』 */
    fun toggleCalendar() {
        showDates { state ->
            val month = state.expandedMonth
            if (month == null) {
                state.copy(expandedMonth = monthToExpand(state.weekStart, state.selectedDate))
            } else {
                state.copy(expandedMonth = null, weekStart = weekToCollapse(month, state.selectedDate))
            }
        }
    }

    /** [전체보기] · [접기] */
    fun toggleExpanded(
        timeSlot: MedicationTimeSlot,
        bundle: ScheduledBundle,
    ) {
        val key = expandedKey(timeSlot, bundle)
        mutableUiState.update {
            it.copy(expandedBundleKeys = if (key in it.expandedBundleKeys) it.expandedBundleKeys - key else it.expandedBundleKeys + key)
        }
    }

    /** 시간대의 『다 먹었어요』 동그라미 */
    fun onTimeSlotTap(slot: TimeSlotMedications) {
        if (mutableUiState.value.canEditChecks) runPlan(planTimeSlotTap(slot))
    }

    /** 묶음 동그라미 */
    fun onBundleTap(
        timeSlot: MedicationTimeSlot,
        bundle: ScheduledBundle,
    ) {
        if (mutableUiState.value.canEditChecks) runPlan(planBundleTap(timeSlot, bundle))
    }

    /** 펼친 목록의 약마다 체크 상자, 팝업 없이 그 약만 바꿈 */
    fun onMedicationTap(
        timeSlot: MedicationTimeSlot,
        bundle: ScheduledBundle,
        medication: ScheduledMedication,
    ) {
        if (!mutableUiState.value.canEditChecks) return
        save(listOf(medication.checkKey(timeSlot, bundle.id)), checked = !medication.isChecked)
    }

    /** 02-03의 답, 바깥을 눌러 닫으면 [AsNeededAnswer.NOT_TAKEN]으로 받음 */
    fun answerConfirmation(answer: AsNeededAnswer) {
        val confirmation = mutableUiState.value.currentConfirmation ?: return
        mutableUiState.update { it.copy(pendingConfirmations = it.pendingConfirmations.drop(1)) }
        save(confirmation.keysToCheck(answer), checked = true)
    }

    private fun syncToday() {
        val today = timeProvider.today()
        mutableUiState.update { it.movedToToday(today) }
    }

    private fun runPlan(plan: CheckPlan) {
        mutableUiState.update { it.copy(pendingConfirmations = plan.confirmations) }
        if (plan.keys.isNotEmpty()) save(plan.keys, plan.checked)
    }

    // 저장을 기다리지 않고 바로 화면에 반영하도록 저장할 차례에 넣기만 함
    private fun save(
        keys: List<MedicationCheckKey>,
        checked: Boolean,
    ) {
        medicationCheckSaver.save(MedicationCheckChange(date = mutableUiState.value.selectedDate, keys = keys, checked = checked))
    }

    private fun onSaveEvent(event: MedicationCheckSaveEvent) {
        when (event) {
            is MedicationCheckSaveEvent.Added -> mutableUiState.update { it.copy(pendingChecks = it.pendingChecks + event.checks) }
            is MedicationCheckSaveEvent.Finished -> onSaveFinished(event)
        }
    }

    // 저장하기 전에 시작한 조회가 늦게 와 방금 저장한 체크를 되돌리지 않게 함, 고리는 서버가 계산하므로 모두 저장한 뒤 다시 조회
    private fun onSaveFinished(event: MedicationCheckSaveEvent.Finished) {
        if (event.saved?.date == mutableUiState.value.selectedDate) checksOrder.tryApply(checksOrder.start())
        mutableUiState.update { it.finished(event) }
        if (event.saved == null) viewModelScope.launch { fetchDailyChecks(mutableUiState.value.selectedDate) }
        if (mutableUiState.value.pendingChecks.isEmpty()) viewModelScope.launch { fetchVisibleDates() }
    }

    // 달력에 보이는 기간이 바뀌면 그 기간의 고리와 진료 있는 날을 조회
    private fun showDates(change: (MedicationRecordUiState) -> MedicationRecordUiState) {
        val before = mutableUiState.value.visibleDates
        mutableUiState.update(change)
        if (mutableUiState.value.visibleDates == before) return
        viewModelScope.launch { fetchVisibleDates() }
    }

    /**
     * 받은 기간만 새 값으로 바꾸고, 나중에 시작한 조회가 먼저 반영됐으면 버려 방금 바뀐 고리를 옛 값으로 되돌리지 않음
     * 실패 · 성공 표시는 응답이 온 때에도 그 기간이 보이고 있을 때만 바꿈
     */
    private suspend fun fetchVisibleDates() {
        val order = calendarOrder.start()
        val range = mutableUiState.value.visibleDates
        val visitDays = visitRepository.getVisitDays(range.start, range.endInclusive)
        val progress = medicationCheckRepository.getProgress(range.start, range.endInclusive)
        if (visitDays !is ApiResult.Success || progress !is ApiResult.Success) {
            if (calendarOrder.isLatest(order)) {
                mutableUiState.update { if (it.visibleDates == range) it.copy(isCalendarLoadFailed = true) else it }
            }
            return
        }
        if (!calendarOrder.tryApply(order)) return
        mutableUiState.update { state ->
            state.copy(
                visitDays = state.visitDays.filterNot { it in range }.toSet() + visitDays.data,
                loadedProgress = state.loadedProgress + progress.data.associateBy { it.date },
                isCalendarLoadFailed = if (state.visibleDates == range) false else state.isCalendarLoadFailed,
            )
        }
    }

    // 보여 주던 기록이 있으면 실패해도 그대로 두고, 불러오는 중이었으면 다시 시도 표시
    private suspend fun fetchDailyChecks(date: LocalDate) {
        val order = checksOrder.start()
        val result = medicationCheckRepository.getDailyChecks(date)
        // 응답이 오는 사이 다른 날짜를 골랐으면 버림
        if (mutableUiState.value.selectedDate != date) return
        if (result is ApiResult.Success) {
            if (checksOrder.tryApply(order)) mutableUiState.update { it.copy(loadedChecks = result.data, loadState = LoadState.Loaded) }
        } else if (checksOrder.isLatest(order)) {
            mutableUiState.update { if (it.loadState == LoadState.Loaded) it else it.copy(loadState = LoadState.LoadFailed) }
        }
    }
}
