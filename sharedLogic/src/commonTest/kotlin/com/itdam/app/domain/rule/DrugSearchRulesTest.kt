package com.itdam.app.domain.rule

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DrugSearchRulesTest {
    @Test
    fun query_needsTwoLettersWithoutSurroundingSpaces() {
        assertNull(drugSearchQuery(""))
        assertNull(drugSearchQuery(" 가 "))
        assertEquals("가상", drugSearchQuery(" 가상 "))
    }

    @Test
    fun longName_isSearchedByFirstLetters() {
        val limit = DrugSearchLimits.QUERY_MAX_LENGTH
        assertEquals("가".repeat(limit), drugSearchQuery("가".repeat(limit + 1)))
        // 자른 자리의 공백도 뺌
        assertEquals("가".repeat(limit - 1), drugSearchQuery("가".repeat(limit - 1) + " 나"))
    }
}
