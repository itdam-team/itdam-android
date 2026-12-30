package com.itdam.app.domain.rule

import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlin.test.Test
import kotlin.test.assertEquals

class CalendarRulesTest {
    @Test
    fun weekStart_isSundayOfThatWeek() {
        val sunday = LocalDate(2026, 11, 15)

        assertEquals(sunday, weekStartOf(sunday))
        assertEquals(sunday, weekStartOf(LocalDate(2026, 11, 18)))
        assertEquals(sunday, weekStartOf(LocalDate(2026, 11, 21)))
    }

    @Test
    fun monthWeeks_fillFirstAndLastRowsWithNeighborMonths() {
        val weeks = monthWeeksOf(YearMonth(2026, 12))

        assertEquals(5, weeks.size)
        assertEquals(LocalDate(2026, 11, 29), weeks.first().first())
        assertEquals(LocalDate(2027, 1, 2), weeks.last().last())
        assertEquals(List(5) { DAYS_IN_WEEK }, weeks.map { it.size })
    }

    @Test
    fun monthWeeks_rowCountFollowsMonthLength() {
        // 2026년 2월은 일요일에 시작하는 28일이라 앞뒤 달 날짜 없이 네 줄
        assertEquals(4, monthWeeksOf(YearMonth(2026, 2)).size)
        assertEquals(LocalDate(2026, 2, 1), monthWeeksOf(YearMonth(2026, 2)).first().first())
        assertEquals(LocalDate(2026, 2, 28), monthWeeksOf(YearMonth(2026, 2)).last().last())
        // 2026년 8월은 토요일에 시작하는 31일이라 여섯 줄
        assertEquals(6, monthWeeksOf(YearMonth(2026, 8)).size)
    }

    @Test
    fun expand_opensMonthOfSelectedDateWhenItIsInShownWeek() {
        val weekAcrossMonths = LocalDate(2026, 11, 29)

        assertEquals(YearMonth(2026, 12), monthToExpand(weekAcrossMonths, selectedDate = LocalDate(2026, 12, 2)))
        assertEquals(YearMonth(2026, 11), monthToExpand(weekAcrossMonths, selectedDate = LocalDate(2026, 12, 21)))
    }

    @Test
    fun collapse_showsWeekOfSelectedDateOrFirstWeekOfMonth() {
        val selectedDate = LocalDate(2026, 12, 21)

        assertEquals(LocalDate(2026, 12, 20), weekToCollapse(YearMonth(2026, 12), selectedDate))
        assertEquals(LocalDate(2026, 11, 1), weekToCollapse(YearMonth(2026, 11), selectedDate))
        // 1일이 일요일이 아닌 달은 앞 달 날짜가 섞인 첫 주
        assertEquals(LocalDate(2026, 12, 27), weekToCollapse(YearMonth(2027, 1), selectedDate))
    }
}
