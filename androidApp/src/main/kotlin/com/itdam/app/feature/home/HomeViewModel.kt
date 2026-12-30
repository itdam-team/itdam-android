package com.itdam.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.nowLocal
import com.itdam.app.domain.model.MedicationCheckChange
import com.itdam.app.domain.model.MedicationCheckKey
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.ScheduledBundle
import com.itdam.app.domain.model.ScheduledMedication
import com.itdam.app.domain.model.TimeSlotMedications
import com.itdam.app.domain.repository.MedicationCheckRepository
import com.itdam.app.domain.repository.SignupRepository
import com.itdam.app.domain.repository.VisitRepository
import com.itdam.app.domain.rule.AsNeededAnswer
import com.itdam.app.domain.rule.CheckPlan
import com.itdam.app.domain.rule.DAYS_IN_WEEK
import com.itdam.app.domain.rule.checkKey
import com.itdam.app.domain.rule.medicationTimeSlotAt
import com.itdam.app.domain.rule.planBundleTap
import com.itdam.app.domain.rule.planTimeSlotTap
import com.itdam.app.domain.rule.weekStartOf
import com.itdam.app.feature.draft.InputDraftSaver
import com.itdam.app.feature.medication.LoadOrder
import com.itdam.app.feature.medication.MedicationCheckSaveEvent
import com.itdam.app.feature.medication.MedicationCheckSaver
import com.itdam.app.feature.medication.expandedKey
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

/** 02-01 홈, 진료 카드 · 주간 달력 · 고른 날짜의 복약 체크 조회와 체크 저장, 02-03 팝업 차례 관리 */
internal class HomeViewModel(
    private val visitRepository: VisitRepository,
    private val medicationCheckRepository: MedicationCheckRepository,
    private val medicationCheckSaver: MedicationCheckSaver,
    private val signupRepository: SignupRepository,
    private val inputDraftSaver: InputDraftSaver,
    private val timeProvider: TimeProvider,
) : ViewModel() {
    private val mutableUiState =
        MutableStateFlow(
            timeProvider.nowLocal().let { now ->
                HomeUiState(
                    today = now.date,
                    weekStart = weekStartOf(now.date),
                    selectedDate = now.date,
                    currentTimeSlot = medicationTimeSlotAt(now.time),
                )
            },
        )
    val uiState: StateFlow<HomeUiState> = mutableUiState.asStateFlow()

    /** 체크를 저장하지 못함, 「저장하지 못했어요」 토스트 */
    val saveFailures: Flow<Unit> = medicationCheckSaver.failures

    private val visitCardsOrder = LoadOrder()
    private val calendarOrder = LoadOrder()
    private val checksOrder = LoadOrder()
    private val userNameOrder = LoadOrder()

    init {
        viewModelScope.launch { medicationCheckSaver.events.collect(::onSaveEvent) }
        viewModelScope.launch {
            val draft = inputDraftSaver.takeDraftToAsk()
            mutableUiState.update { it.copy(draftToResume = draft) }
        }
        load()
    }

    /** "작성하던 내용이 있어요"에 답함, [나중에]를 골라도 적던 내용은 남아 그 화면에 들어가면 이어서 적음 */
    fun answerResume() {
        val draft = mutableUiState.value.draftToResume ?: return
        mutableUiState.update { it.copy(draftToResume = null) }
        inputDraftSaver.markAsked(draft)
    }

    /**
     * 진료 카드 · 보이는 주 · 고른 날짜의 약을 함께 조회
     * 진료 카드를 불러오지 못하면 홈 전체에, 달력이나 약만 불러오지 못하면 그 자리에 다시 시도 표시
     */
    fun load() {
        syncNow()
        mutableUiState.update {
            it.copy(
                loadState = LoadState.Loading,
                medicationLoadState = if (it.loadedChecks == null) LoadState.Loading else it.medicationLoadState,
            )
        }
        viewModelScope.launch {
            val loaded = fetchVisitCards()
            mutableUiState.update { it.copy(loadState = if (loaded) LoadState.Loaded else LoadState.LoadFailed) }
        }
        fetchCalendarAndMedication()
        viewModelScope.launch { fetchUserName() }
    }

    /**
     * 다른 화면에서 돌아올 때 불러오는 표시 없이 다시 조회, 처음 불러오기 전이면 하지 않음
     * 그사이 날짜가 바뀌었으면 오늘을 다시 읽어 머리글과 진료 카드를 새 오늘로 맞추고, 오늘을 보고 있었으면 약 구역도 새 오늘로 옮김
     * 복약 알림 시각이 지났으면 약 구역도 지금 시간대로 바꿈
     * 실패하면 마지막으로 불러온 내용을 유지하고, 새 오늘로 옮겨 보여 줄 약이 없으면 약 구역에 다시 시도 표시
     */
    fun refresh() {
        if (mutableUiState.value.loadState != LoadState.Loaded) return
        syncNow()
        viewModelScope.launch { fetchVisitCards() }
        fetchCalendarAndMedication()
        viewModelScope.launch { fetchUserName() }
    }

    /** 약 구역만 다시 조회, 약 구역의 [다시 시도] */
    fun retryMedication() {
        mutableUiState.update { it.copy(medicationLoadState = LoadState.Loading) }
        val date = mutableUiState.value.selectedDate
        viewModelScope.launch { fetchDailyChecks(date) }
    }

    /** 달력 아래의 [다시 시도], 보이는 주의 고리와 진료 있는 날만 다시 조회 */
    fun retryCalendar() {
        viewModelScope.launch { fetchWeek(mutableUiState.value.weekStart) }
    }

    /** 달력 날짜를 누르면 약 구역만 그 날짜로 바뀜, 진료 카드는 그대로 */
    fun selectDate(date: LocalDate) {
        if (date == mutableUiState.value.selectedDate) return
        mutableUiState.update {
            it.copy(
                selectedDate = date,
                loadedChecks = null,
                leftChecks = it.keptLeftChecks(),
                expandedBundleKeys = emptySet(),
                medicationLoadState = LoadState.Loading,
            )
        }
        viewModelScope.launch { fetchDailyChecks(date) }
    }

    /** [오늘], 오늘이 든 주로 돌아가 약 구역도 오늘로 바꿈 */
    fun goToToday() = openDate(mutableUiState.value.today)

    /** [date]가 든 주를 보이고 약 구역도 그 날짜로 바꿈, 06-04의 알림에서 올 때도 사용 */
    fun openDate(date: LocalDate) {
        showWeek(weekStartOf(date))
        selectDate(date)
    }

    /** 달력을 좌우로 밀어 앞뒤 주로 옮김, [weeks]가 음수면 앞 주 */
    fun moveWeek(weeks: Int) {
        showWeek(mutableUiState.value.weekStart.plus(weeks * DAYS_IN_WEEK, DateTimeUnit.DAY))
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

    private fun syncNow() {
        val now = timeProvider.nowLocal()
        mutableUiState.update { it.movedToToday(now.date).copy(currentTimeSlot = medicationTimeSlotAt(now.time)) }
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
        if (mutableUiState.value.pendingChecks.isEmpty()) viewModelScope.launch { fetchWeek(mutableUiState.value.weekStart) }
    }

    private fun showWeek(weekStart: LocalDate) {
        if (weekStart == mutableUiState.value.weekStart) return
        mutableUiState.update { it.copy(weekStart = weekStart, visitDays = emptySet(), loadedProgress = emptyMap()) }
        viewModelScope.launch { fetchWeek(weekStart) }
    }

    // 건강 카드 바의 이름, 불러오지 못하면 이름 자리만 비우고 홈은 그대로
    private suspend fun fetchUserName() {
        val order = userNameOrder.start()
        val result = signupRepository.getBasicInfo()
        if (result is ApiResult.Success && userNameOrder.tryApply(order)) mutableUiState.update { it.copy(userName = result.data?.name) }
    }

    // 달력과 약은 서로 기다리지 않고 따로 조회
    private fun fetchCalendarAndMedication() {
        val state = mutableUiState.value
        viewModelScope.launch { fetchWeek(state.weekStart) }
        viewModelScope.launch { fetchDailyChecks(state.selectedDate) }
    }

    private suspend fun fetchVisitCards(): Boolean {
        val order = visitCardsOrder.start()
        val result = visitRepository.getUpcomingVisitCards()
        if (result !is ApiResult.Success) return false
        if (visitCardsOrder.tryApply(order)) mutableUiState.update { it.copy(visitCards = result.data) }
        return true
    }

    // 응답이 오는 사이 다른 주로 밀었거나 나중에 시작한 조회가 먼저 반영됐으면 값과 실패 표시 모두 버림
    private suspend fun fetchWeek(weekStart: LocalDate) {
        val order = calendarOrder.start()
        val weekEnd = weekStart.plus(DAYS_IN_WEEK - 1, DateTimeUnit.DAY)
        val visitDays = visitRepository.getVisitDays(weekStart, weekEnd)
        val progress = medicationCheckRepository.getProgress(weekStart, weekEnd)
        if (visitDays !is ApiResult.Success || progress !is ApiResult.Success) {
            if (calendarOrder.isLatest(order)) {
                mutableUiState.update { if (it.weekStart == weekStart) it.copy(isCalendarLoadFailed = true) else it }
            }
            return
        }
        if (!calendarOrder.tryApply(order)) return
        mutableUiState.update {
            if (it.weekStart != weekStart) {
                it
            } else {
                it.copy(
                    visitDays = visitDays.data,
                    loadedProgress = progress.data.associateBy { day -> day.date },
                    isCalendarLoadFailed = false,
                )
            }
        }
    }

    // 보여 주던 약이 있으면 실패해도 그대로 두고, 불러오는 중이었으면 약 구역에 다시 시도 표시
    private suspend fun fetchDailyChecks(date: LocalDate) {
        val order = checksOrder.start()
        val result = medicationCheckRepository.getDailyChecks(date)
        // 응답이 오는 사이 다른 날짜를 골랐으면 버림
        if (mutableUiState.value.selectedDate != date) return
        if (result is ApiResult.Success) {
            if (checksOrder.tryApply(order)) {
                mutableUiState.update { it.copy(loadedChecks = result.data, medicationLoadState = LoadState.Loaded) }
            }
        } else if (checksOrder.isLatest(order)) {
            mutableUiState.update {
                if (it.medicationLoadState == LoadState.Loaded) it else it.copy(medicationLoadState = LoadState.LoadFailed)
            }
        }
    }
}
