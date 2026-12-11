package com.itdam.app.core.time

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

class TimeProviderTest {

    @Test
    fun fixedTimeProvider_returnsGivenInstant() {
        val instant = Instant.parse("2026-11-11T00:00:00Z")
        assertEquals(instant, FixedTimeProvider(instant).now())
    }

    @Test
    fun localTimeUsesSeoulTimeZone() {
        // UTC 11월 10일 15:30 = 서울 11월 11일 00:30
        val provider = FixedTimeProvider(Instant.parse("2026-11-10T15:30:00Z"))

        assertEquals(LocalDateTime(2026, 11, 11, 0, 30), provider.nowLocal())
        assertEquals(LocalDate(2026, 11, 11), provider.today())
    }
}
