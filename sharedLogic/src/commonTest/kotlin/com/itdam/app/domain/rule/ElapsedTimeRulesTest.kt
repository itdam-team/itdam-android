package com.itdam.app.domain.rule

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class ElapsedTimeRulesTest {
    // 앱 기준 시간대로 2026-11-20 00:30, 세계 표준시로는 전날
    private val sentAt = Instant.parse("2026-11-19T15:30:00Z")

    private fun after(elapsed: Duration): ElapsedTime = elapsedTimeOf(sentAt = sentAt, now = sentAt + elapsed)

    @Test
    fun underOneDay_changesUnitAtEachBoundary() {
        assertEquals(ElapsedTime.JustNow, after(59.seconds))
        assertEquals(ElapsedTime.Minutes(1), after(1.minutes))
        assertEquals(ElapsedTime.Minutes(59), after(1.hours - 1.seconds))
        assertEquals(ElapsedTime.Hours(1), after(1.hours))
        assertEquals(ElapsedTime.Hours(23), after(1.days - 1.seconds))
    }

    @Test
    fun days_untilSevenThenDateInAppTimeZone() {
        assertEquals(ElapsedTime.Days(1), after(1.days))
        assertEquals(ElapsedTime.Days(7), after(8.days - 1.seconds))
        assertEquals(ElapsedTime.OnDate(LocalDate(year = 2026, month = 11, day = 20)), after(8.days))
    }

    @Test
    fun futureTime_isJustNow() {
        assertEquals(ElapsedTime.JustNow, after(-(5.minutes)))
    }
}
