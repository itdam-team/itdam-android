package com.itdam.app.feature.home

import com.itdam.app.domain.model.DailyMedicationChecks
import com.itdam.app.domain.model.DailyMedicationProgress
import com.itdam.app.domain.model.VisitCard
import com.itdam.app.feature.questionnaire.LoadState
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** 02-01 홈 화면 상태, 주간 달력 · 진료 카드 · 고른 날짜의 약 구역 */
internal data class HomeUiState(
    val today: LocalDate,
    val weekStart: LocalDate,
    val selectedDate: LocalDate,
    val loadState: LoadState = LoadState.Loading,
    val visitCards: List<VisitCard> = emptyList(),
    val visitDays: Set<LocalDate> = emptySet(),
    val progress: Map<LocalDate, DailyMedicationProgress> = emptyMap(),
    val medicationLoadState: LoadState = LoadState.Loading,
    val dailyChecks: DailyMedicationChecks? = null,
) {
    /** 보이는 주의 일요일부터 토요일까지 */
    val weekDates: List<LocalDate>
        get() = (0 until DAYS_IN_WEEK).map { weekStart.plus(it, DateTimeUnit.DAY) }
}

internal const val DAYS_IN_WEEK = 7
