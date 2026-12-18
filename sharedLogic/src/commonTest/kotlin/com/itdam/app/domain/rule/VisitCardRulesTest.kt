package com.itdam.app.domain.rule

import com.itdam.app.domain.model.VisitCard
import com.itdam.app.domain.model.VisitCardStatus
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class VisitCardRulesTest {
    private val today = LocalDate(2026, 11, 20)

    @Test
    fun daysLeft_isZeroOnVisitDay() {
        assertEquals(0, card(today).daysLeft(today))
        assertEquals(2, card(LocalDate(2026, 11, 22)).daysLeft(today))
    }

    @Test
    fun headline_usesNearestUpcomingVisit() {
        val cards = listOf(card(LocalDate(2026, 12, 6)), card(LocalDate(2026, 11, 22)))

        assertEquals(VisitHeadline.DaysLeft(2), visitHeadline(cards, today))
    }

    @Test
    fun headline_isTodayOnVisitDay() {
        assertEquals(VisitHeadline.Today, visitHeadline(listOf(card(today), card(LocalDate(2026, 11, 22))), today))
    }

    @Test
    fun headline_isNoVisitWhenEmptyOrOnlyPast() {
        assertEquals(VisitHeadline.NoVisit, visitHeadline(emptyList(), today))
        assertEquals(VisitHeadline.NoVisit, visitHeadline(listOf(card(LocalDate(2026, 11, 19))), today))
    }

    @Test
    fun actions_changeByStatus() {
        assertEquals(listOf(VisitCardAction.WRITE_PREP_MEMO), card(today, VisitCardStatus.BEFORE_MEMO).actions)
        assertEquals(listOf(VisitCardAction.ADD_MEMO), card(today, VisitCardStatus.AFTER_MEMO).actions)
        assertEquals(
            listOf(VisitCardAction.ADD_MEMO, VisitCardAction.START_VISIT),
            card(today, VisitCardStatus.VISIT_DAY).actions,
        )
        assertEquals(
            listOf(VisitCardAction.ADD_MEMO, VisitCardAction.WRITE_SUMMARY),
            card(today, VisitCardStatus.VISIT_STARTED).actions,
        )
    }

    @Test
    fun actions_completedVisitHasOneSummaryButton() {
        val past = LocalDate(2026, 11, 19)
        assertEquals(listOf(VisitCardAction.WRITE_SUMMARY), card(past, VisitCardStatus.COMPLETED).actions)
        assertEquals(
            listOf(VisitCardAction.VIEW_SUMMARY),
            card(past, VisitCardStatus.COMPLETED).copy(hasSummary = true).actions,
        )
    }

    private fun card(
        date: LocalDate,
        status: VisitCardStatus = VisitCardStatus.BEFORE_MEMO,
    ) = VisitCard(
        id = "visit-$date",
        date = date,
        time = LocalTime(hour = 14, minute = 0),
        hospitalName = "예시내과",
        status = status,
    )
}
