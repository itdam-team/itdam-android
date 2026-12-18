package com.itdam.app.domain.rule

import com.itdam.app.domain.model.VisitCard
import com.itdam.app.domain.model.VisitCardStatus
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** 03-01 기간 선택지, 처음 값은 [ALL] */
public enum class VisitPeriod {
    /** 전체 */
    ALL,

    /** 이번 달 */
    THIS_MONTH,

    /** 이번 주, 홈 주간 달력과 같은 일요일부터 토요일까지 */
    THIS_WEEK,

    /** 올해 */
    THIS_YEAR,

    /** 오늘 */
    TODAY,
}

/** 03-01 탭 칩, 처음 값은 [ALL] */
public enum class VisitListTab {
    /** [전체], 다가오는 진료 먼저 그 아래 지난 진료 */
    ALL,

    /** [예약], 다가오는 진료만 */
    UPCOMING,

    /** [지난 진료], 지난 진료만 */
    PAST,
}

/**
 * 03-01 진료 목록에 보여 줄 카드와 탭 칩의 건수
 *
 * @param upcomingCount [예약 n]의 n, 고른 기간 안의 다가오는 진료 수
 * @param pastCount [지난 진료 n]의 n, 고른 기간 안의 지난 진료 수
 */
public data class VisitListResult(
    public val cards: List<VisitCard>,
    public val upcomingCount: Int,
    public val pastCount: Int,
)

/** 지난 진료 카드인지 */
public val VisitCard.isPast: Boolean
    get() = status == VisitCardStatus.COMPLETED

/**
 * 기간과 탭을 함께 적용한 진료 목록, 다가오는 진료는 가까운 순 · 지난 진료는 최근 순
 * 임시 - 진료 목록 API 정해지면 교체, 서버가 거르지 않는 동안 앱에서 거름
 */
public fun visitList(
    cards: List<VisitCard>,
    period: VisitPeriod,
    tab: VisitListTab,
    today: LocalDate,
): VisitListResult {
    val inPeriod = cards.filter { period.contains(it.date, today) }
    val upcoming = inPeriod.filterNot { it.isPast }.sortedWith(VisitCardOrder)
    val past = inPeriod.filter { it.isPast }.sortedWith(VisitCardOrder.reversed())
    val shown =
        when (tab) {
            VisitListTab.ALL -> upcoming + past
            VisitListTab.UPCOMING -> upcoming
            VisitListTab.PAST -> past
        }
    return VisitListResult(cards = shown, upcomingCount = upcoming.size, pastCount = past.size)
}

/** [date]가 [today] 기준으로 이 기간 안에 드는지 */
public fun VisitPeriod.contains(
    date: LocalDate,
    today: LocalDate,
): Boolean =
    when (this) {
        VisitPeriod.ALL -> {
            true
        }

        VisitPeriod.THIS_MONTH -> {
            date.year == today.year && date.month == today.month
        }

        VisitPeriod.THIS_WEEK -> {
            val weekStart = today.minus(today.dayOfWeek.isoDayNumber % DAYS_IN_WEEK, DateTimeUnit.DAY)
            date >= weekStart && date <= weekStart.plus(DAYS_IN_WEEK - 1, DateTimeUnit.DAY)
        }

        VisitPeriod.THIS_YEAR -> {
            date.year == today.year
        }

        VisitPeriod.TODAY -> {
            date == today
        }
    }

// 이번 주를 일요일부터 세려고 월요일 1 ~ 일요일 7인 요일 번호를 7로 나눈 나머지만큼 되돌아감
// 임시 - 화면정의서 03-01 "이번 주" 범위가 확정되면 교체, 지금은 홈 주간 달력과 같은 일요일 시작
private const val DAYS_IN_WEEK = 7
