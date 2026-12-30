package com.itdam.app.domain.rule

import kotlin.test.Test
import kotlin.test.assertEquals

class PeriodRulesTest {
    @Test
    fun years_runFromCurrentYearDownToBirthYear() {
        assertEquals(listOf(2026, 2025, 2024), selectableYears(birthYear = 2024, currentYear = 2026))
    }

    @Test
    fun years_showCurrentYearWhenBirthYearIsLater() {
        assertEquals(listOf(2026), selectableYears(birthYear = 2027, currentYear = 2026))
    }
}
