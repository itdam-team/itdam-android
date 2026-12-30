package com.itdam.app.domain.rule

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.yearMonth

/** 달력 한 줄의 날짜 수 */
public const val DAYS_IN_WEEK: Int = 7

/**
 * [date]가 든 주의 일요일, 달력은 일요일부터 토요일까지
 * 월요일 1 ~ 일요일 7인 요일 번호를 7로 나눈 나머지만큼 되돌아감
 */
public fun weekStartOf(date: LocalDate): LocalDate = date.minus(date.dayOfWeek.isoDayNumber % DAYS_IN_WEEK, DateTimeUnit.DAY)

/** [weekStart]부터 토요일까지 7일 */
public fun weekDatesOf(weekStart: LocalDate): List<LocalDate> = (0 until DAYS_IN_WEEK).map { weekStart.plus(it, DateTimeUnit.DAY) }

/**
 * 월간 달력에 그릴 주 목록, 1일이 든 주부터 마지막 날이 든 주까지 4 ~ 6줄
 * 첫 줄과 마지막 줄의 빈자리는 앞뒤 달 날짜로 채움
 */
public fun monthWeeksOf(month: YearMonth): List<List<LocalDate>> =
    generateSequence(weekStartOf(month.firstDay)) { it.plus(DAYS_IN_WEEK, DateTimeUnit.DAY) }
        .takeWhile { it <= month.lastDay }
        .map { weekDatesOf(it) }
        .toList()

/**
 * 주간 띠에서 월간 달력을 펼칠 때 열 달
 * 보고 있던 주에 고른 날짜가 있으면 그 날짜의 달, 없으면 그 주 첫날의 달
 */
public fun monthToExpand(
    weekStart: LocalDate,
    selectedDate: LocalDate,
): YearMonth = if (weekStartOf(selectedDate) == weekStart) selectedDate.yearMonth else weekStart.yearMonth

/**
 * 월간 달력을 접을 때 주간 띠에 보일 주의 일요일
 * 보고 있던 달에 고른 날짜가 있으면 그 날짜의 주, 없으면 그 달 첫 주
 */
public fun weekToCollapse(
    month: YearMonth,
    selectedDate: LocalDate,
): LocalDate = weekStartOf(if (selectedDate.yearMonth == month) selectedDate else month.firstDay)
