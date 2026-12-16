package com.itdam.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.today
import com.itdam.app.domain.repository.MedicationCheckRepository
import com.itdam.app.domain.repository.VisitRepository
import com.itdam.app.feature.questionnaire.LoadState
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** 02-01 홈, 진료 카드 · 주간 달력 · 고른 날짜의 복약 체크 조회 */
internal class HomeViewModel(
    private val visitRepository: VisitRepository,
    private val medicationCheckRepository: MedicationCheckRepository,
    timeProvider: TimeProvider,
) : ViewModel() {
    private val mutableUiState =
        MutableStateFlow(
            timeProvider.today().let { today -> HomeUiState(today = today, weekStart = weekStartOf(today), selectedDate = today) },
        )
    val uiState: StateFlow<HomeUiState> = mutableUiState.asStateFlow()

    init {
        load()
    }

    /** 진료 카드 · 보이는 주 · 고른 날짜의 약을 한 번에 조회, 하나라도 실패하면 다시 시도 화면 */
    fun load() {
        mutableUiState.update { it.copy(loadState = LoadState.Loading) }
        viewModelScope.launch {
            val loaded = fetchAll()
            mutableUiState.update { it.copy(loadState = if (loaded) LoadState.Loaded else LoadState.LoadFailed) }
        }
    }

    /** 다른 화면에서 돌아올 때 불러오는 표시 없이 다시 조회, 처음 불러오기 전이면 하지 않음 */
    fun refresh() {
        if (mutableUiState.value.loadState != LoadState.Loaded) return
        viewModelScope.launch { fetchAll() }
    }

    /** 달력 날짜를 누르면 약 구역만 그 날짜로 바뀜, 진료 카드는 그대로 */
    fun selectDate(date: LocalDate) {
        if (date == mutableUiState.value.selectedDate) return
        mutableUiState.update {
            it.copy(selectedDate = date, dailyChecks = null, medicationLoadState = LoadState.Loading)
        }
        viewModelScope.launch {
            if (!fetchDailyChecks(date)) mutableUiState.update { it.copy(medicationLoadState = LoadState.LoadFailed) }
        }
    }

    /** 달력을 좌우로 밀어 앞뒤 주로 옮김, [weeks]가 음수면 앞 주 */
    fun moveWeek(weeks: Int) {
        showWeek(mutableUiState.value.weekStart.plus(weeks * DAYS_IN_WEEK, DateTimeUnit.DAY))
    }

    private fun showWeek(weekStart: LocalDate) {
        if (weekStart == mutableUiState.value.weekStart) return
        mutableUiState.update { it.copy(weekStart = weekStart, visitDays = emptySet(), progress = emptyMap()) }
        viewModelScope.launch {
            if (!fetchWeek(weekStart)) mutableUiState.update { it.copy(medicationLoadState = LoadState.LoadFailed) }
        }
    }

    private suspend fun fetchAll(): Boolean {
        val state = mutableUiState.value
        val visits = viewModelScope.async { visitRepository.getUpcomingVisitCards() }
        val week = viewModelScope.async { fetchWeek(state.weekStart) }
        val daily = viewModelScope.async { fetchDailyChecks(state.selectedDate) }
        val visitResult = visits.await()
        if (visitResult is ApiResult.Success) mutableUiState.update { it.copy(visitCards = visitResult.data) }
        return visitResult is ApiResult.Success && week.await() && daily.await()
    }

    private suspend fun fetchWeek(weekStart: LocalDate): Boolean {
        val weekEnd = weekStart.plus(DAYS_IN_WEEK - 1, DateTimeUnit.DAY)
        val visitDays = visitRepository.getVisitDays(weekStart, weekEnd)
        val progress = medicationCheckRepository.getProgress(weekStart, weekEnd)
        if (visitDays !is ApiResult.Success || progress !is ApiResult.Success) return false
        // 응답이 오는 사이 다른 주로 밀었으면 버림
        mutableUiState.update {
            if (it.weekStart !=
                weekStart
            ) {
                it
            } else {
                it.copy(visitDays = visitDays.data, progress = progress.data.associateBy { day -> day.date })
            }
        }
        return true
    }

    private suspend fun fetchDailyChecks(date: LocalDate): Boolean {
        val result = medicationCheckRepository.getDailyChecks(date)
        if (result !is ApiResult.Success) return false
        // 응답이 오는 사이 다른 날짜를 골랐으면 버림
        mutableUiState.update {
            if (it.selectedDate != date) it else it.copy(dailyChecks = result.data, medicationLoadState = LoadState.Loaded)
        }
        return true
    }
}

/** [date]가 든 주의 일요일, 달력은 일요일부터 (2026-12-16 사용자 결정) */
internal fun weekStartOf(date: LocalDate): LocalDate = date.minus(date.dayOfWeek.isoDayNumber % DAYS_IN_WEEK, DateTimeUnit.DAY)
