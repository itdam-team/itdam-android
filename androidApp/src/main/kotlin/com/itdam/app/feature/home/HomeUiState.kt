package com.itdam.app.feature.home

import com.itdam.app.domain.model.DailyMedicationChecks
import com.itdam.app.domain.model.DailyMedicationProgress
import com.itdam.app.domain.model.VisitCard
import com.itdam.app.domain.rule.VisitHeadline
import com.itdam.app.domain.rule.daysLeft
import com.itdam.app.domain.rule.visitHeadline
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

    /** 진료 캐러셀 위 제목 */
    val headline: VisitHeadline
        get() = visitHeadline(visitCards, today)

    /** 캐러셀에 놓을 오늘과 앞으로의 진료, 가까운 진료부터 */
    val upcomingVisitCards: List<VisitCard>
        get() = visitCards.filter { it.daysLeft(today) >= 0 }.sortedBy { it.dateTime }
}

internal const val DAYS_IN_WEEK = 7
