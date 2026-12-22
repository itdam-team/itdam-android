package com.itdam.app.feature.home

import kotlinx.datetime.LocalDate

/** 『11월 9일 (화)』처럼 머리글에 쓰는 날짜 */
internal fun LocalDate.headerText(): String = "${month.ordinal + 1}$MONTH_SUFFIX ${day}$DAY_SUFFIX (${dayOfWeekText()})"

/** 「11월 18일 수요일」처럼 다른 날짜를 볼 때 쓰는 날짜 */
internal fun LocalDate.fullDayText(): String = "${month.ordinal + 1}$MONTH_SUFFIX ${day}$DAY_SUFFIX ${dayOfWeekText()}$WEEKDAY_SUFFIX"

/** 「11월 26일」처럼 요일 없이 쓰는 날짜 */
internal fun LocalDate.monthDayText(): String = "${month.ordinal + 1}$MONTH_SUFFIX ${day}$DAY_SUFFIX"

/** 일 ~ 토 한 글자 */
internal fun LocalDate.dayOfWeekText(): String = DAY_OF_WEEK_TEXTS[dayOfWeek.ordinal]

private const val MONTH_SUFFIX = "월"
private const val DAY_SUFFIX = "일"
private const val WEEKDAY_SUFFIX = "요일"

// kotlinx-datetime DayOfWeek 순서(월 ~ 일)
private val DAY_OF_WEEK_TEXTS = listOf("월", "화", "수", "목", "금", "토", "일")
