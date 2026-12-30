package com.itdam.app.domain.rule

import com.itdam.app.domain.model.VisitCard
import com.itdam.app.domain.model.VisitCardStatus
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VisitListRulesTest {
    // 2026-11-20 금요일, 이번 주는 11-15 일요일부터 11-21 토요일까지
    private val today = LocalDate(2026, 11, 20)

    private val upcomingSoon = card("soon", LocalDate(2026, 11, 21))
    private val upcomingLater = card("later", LocalDate(2026, 12, 6))
    private val upcomingToday = card("today", today, status = VisitCardStatus.VISIT_DAY)
    private val pastRecent = card("recent", LocalDate(2026, 11, 15), status = VisitCardStatus.COMPLETED)
    private val pastOld = card("old", LocalDate(2026, 9, 27), status = VisitCardStatus.COMPLETED)
    private val all = listOf(pastOld, upcomingLater, pastRecent, upcomingSoon, upcomingToday)

    @Test
    fun allTab_upcomingNearestFirstThenPastLatestFirst() {
        val result = visitList(all, VisitPeriod.ALL, VisitListTab.ALL, today)

        assertEquals(listOf("today", "soon", "later", "recent", "old"), result.cards.map { it.id })
        assertEquals(3, result.upcomingCount)
        assertEquals(2, result.pastCount)
    }

    @Test
    fun tabs_showOnlyUpcomingOrPast() {
        assertEquals(
            listOf("today", "soon", "later"),
            visitList(all, VisitPeriod.ALL, VisitListTab.UPCOMING, today).cards.map { it.id },
        )
        assertEquals(listOf("recent", "old"), visitList(all, VisitPeriod.ALL, VisitListTab.PAST, today).cards.map { it.id })
    }

    @Test
    fun periodAndTab_applyTogetherAndCountWithinPeriod() {
        val result = visitList(all, VisitPeriod.THIS_MONTH, VisitListTab.PAST, today)

        assertEquals(listOf("recent"), result.cards.map { it.id })
        assertEquals(2, result.upcomingCount)
        assertEquals(1, result.pastCount)
    }

    @Test
    fun thisWeek_isSundayToSaturday() {
        assertTrue(VisitPeriod.THIS_WEEK.contains(LocalDate(2026, 11, 15), today))
        assertTrue(VisitPeriod.THIS_WEEK.contains(LocalDate(2026, 11, 21), today))
        assertFalse(VisitPeriod.THIS_WEEK.contains(LocalDate(2026, 11, 14), today))
        assertFalse(VisitPeriod.THIS_WEEK.contains(LocalDate(2026, 11, 22), today))
    }

    @Test
    fun periods_monthYearToday() {
        assertTrue(VisitPeriod.THIS_YEAR.contains(LocalDate(2026, 1, 1), today))
        assertFalse(VisitPeriod.THIS_YEAR.contains(LocalDate(2027, 1, 1), today))
        assertFalse(VisitPeriod.THIS_MONTH.contains(LocalDate(2026, 12, 1), today))
        assertTrue(VisitPeriod.TODAY.contains(today, today))
        assertFalse(VisitPeriod.TODAY.contains(LocalDate(2026, 11, 21), today))
    }

    @Test
    fun emptyWhenNothingInPeriod() {
        val result = visitList(all, VisitPeriod.TODAY, VisitListTab.PAST, today)

        assertTrue(result.cards.isEmpty())
        assertEquals(0, result.pastCount)
    }

    private fun card(
        id: String,
        date: LocalDate,
        status: VisitCardStatus = VisitCardStatus.BEFORE_MEMO,
    ) = VisitCard(id = id, date = date, time = LocalTime(hour = 10, minute = 0), hospitalName = "예시내과", status = status)
}
