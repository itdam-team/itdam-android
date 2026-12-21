package com.itdam.app.domain.rule

import com.itdam.app.domain.model.VisitCard
import com.itdam.app.domain.model.VisitCardStatus
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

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

    @Test
    fun selectableVisits_todayFirstThenNearest() {
        val cards =
            listOf(
                card(LocalDate(2026, 11, 25)),
                visitAt(id = "no-time", time = null),
                visitAt(id = "afternoon", time = LocalTime(16, 0)),
                visitAt(id = "morning", time = LocalTime(9, 0)),
            )

        assertEquals(
            listOf("morning", "afternoon", "no-time", "visit-2026-11-25"),
            selectableVisits(cards, today).map { it.id },
        )
    }

    @Test
    fun selectableVisits_excludesPastAndSummarized() {
        val cards =
            listOf(
                card(LocalDate(2026, 11, 19), VisitCardStatus.COMPLETED),
                visitAt(id = "summarized", time = LocalTime(9, 0)).copy(hasSummary = true),
            )

        assertEquals(emptyList(), selectableVisits(cards, today))
    }

    @Test
    fun visitToConfirm_picksClosestTimeEvenIfAlreadyPassed() {
        val cards = listOf(visitAt(id = "two", time = LocalTime(14, 0)), visitAt(id = "four", time = LocalTime(16, 0)))

        assertEquals("two", visitToConfirm(cards, today.atTime(14, 40))?.id)
        assertEquals("four", visitToConfirm(cards, today.atTime(15, 1))?.id)
    }

    @Test
    fun visitToConfirm_picksEarlierWhenEquallyClose() {
        val cards = listOf(visitAt(id = "four", time = LocalTime(16, 0)), visitAt(id = "two", time = LocalTime(14, 0)))

        assertEquals("two", visitToConfirm(cards, today.atTime(15, 0))?.id)
    }

    @Test
    fun visitToConfirm_picksVisitWithoutTimeOnlyWhenNothingElse() {
        val noTime = visitAt(id = "no-time", time = null)
        val late = visitAt(id = "late", time = LocalTime(23, 30))

        assertEquals("late", visitToConfirm(listOf(noTime, late), today.atTime(0, 10))?.id)
        assertEquals("no-time", visitToConfirm(listOf(noTime), today.atTime(0, 10))?.id)
    }

    @Test
    fun visitToConfirm_isNullWithoutTodayVisitToStart() {
        val cards =
            listOf(
                card(LocalDate(2026, 11, 22)),
                visitAt(id = "summarized", time = LocalTime(9, 0)).copy(hasSummary = true),
            )

        assertNull(visitToConfirm(cards, today.atTime(9, 0)))
    }

    private fun visitAt(
        id: String,
        time: LocalTime?,
    ) = card(today, VisitCardStatus.VISIT_DAY).copy(id = id, time = time)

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
