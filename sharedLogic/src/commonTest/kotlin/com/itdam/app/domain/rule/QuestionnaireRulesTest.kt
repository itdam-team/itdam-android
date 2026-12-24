package com.itdam.app.domain.rule

import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.model.QuestionnaireItem.CURRENT_MEDICATION
import com.itdam.app.domain.model.QuestionnaireItem.DIAGNOSED_DISEASE
import com.itdam.app.domain.model.QuestionnaireItem.DRUG_REACTION
import com.itdam.app.domain.model.QuestionnaireItem.SURGERY_HOSPITALIZATION
import com.itdam.app.domain.model.QuestionnaireItemStatus
import com.itdam.app.domain.model.QuestionnaireItemStatus.COMPLETED
import com.itdam.app.domain.model.QuestionnaireItemStatus.SKIPPED
import com.itdam.app.domain.model.QuestionnaireItemStatus.UNANSWERED
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class QuestionnaireRulesTest {
    @Test
    fun laterUnanswered_skipsAnsweredItemsAndLooksOnlyAfter() {
        val statuses = statusesOf(UNANSWERED, COMPLETED, SKIPPED, UNANSWERED)

        assertEquals(CURRENT_MEDICATION, findLaterUnansweredItem(statuses, DRUG_REACTION))
        assertNull(findLaterUnansweredItem(statuses, CURRENT_MEDICATION))
    }

    @Test
    fun nextUnanswered_prefersLaterItemThenWrapsToEarlier() {
        val statuses = statusesOf(UNANSWERED, COMPLETED, UNANSWERED, COMPLETED)

        assertEquals(SURGERY_HOSPITALIZATION, findNextUnansweredItem(statuses, DRUG_REACTION))
        assertEquals(DIAGNOSED_DISEASE, findNextUnansweredItem(statuses, CURRENT_MEDICATION))
    }

    @Test
    fun nextUnanswered_isNullWhenAllAnswered() {
        val statuses = statusesOf(COMPLETED, SKIPPED, COMPLETED, SKIPPED)

        assertNull(findNextUnansweredItem(statuses, DIAGNOSED_DISEASE))
        assertFalse(hasUnansweredItem(statuses))
    }

    @Test
    fun firstUnanswered_isLowestNumberedItem() {
        assertEquals(DRUG_REACTION, findFirstUnansweredItem(statusesOf(COMPLETED, UNANSWERED, SKIPPED, UNANSWERED)))
        assertNull(findFirstUnansweredItem(statusesOf(COMPLETED, SKIPPED, COMPLETED, SKIPPED)))
    }

    @Test
    fun answeredCount_includesSkippedItems() {
        assertEquals(3, countAnsweredItems(statusesOf(COMPLETED, SKIPPED, UNANSWERED, COMPLETED)))
    }

    @Test
    fun missingStatus_isTreatedAsUnanswered() {
        val statuses = mapOf(DIAGNOSED_DISEASE to COMPLETED)

        assertEquals(1, countAnsweredItems(statuses))
        assertTrue(hasUnansweredItem(statuses))
        assertEquals(DRUG_REACTION, findLaterUnansweredItem(statuses, DIAGNOSED_DISEASE))
    }

    private fun statusesOf(vararg statuses: QuestionnaireItemStatus): Map<QuestionnaireItem, QuestionnaireItemStatus> =
        QuestionnaireItem.entries.zip(statuses).toMap()
}
