package com.itdam.app.domain.rule

import com.itdam.app.domain.model.NextVisitAnswer
import com.itdam.app.domain.model.VisitDisease
import com.itdam.app.domain.model.VisitSchedule
import com.itdam.app.domain.model.VisitSummary
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VisitSummaryRulesTest {
    private val today = LocalDate(year = 2026, month = 11, day = 22)
    private val yesterday = LocalDate(year = 2026, month = 11, day = 21)
    private val nextDate = LocalDate(year = 2027, month = 2, day = 22)
    private val nextTime = LocalTime(hour = 10, minute = 30)
    private val schedule =
        VisitSchedule(
            hospitalText = "예시내과",
            date = today,
            time = LocalTime(hour = 14, minute = 0),
            disease = VisitDisease.OTHER,
            customDiseaseName = "위염",
            prepNote = "이번 진료의 준비할 것",
        )

    @Test
    fun asksToEndVisit_onlyWhenSavingTodayVisitFirstTime() {
        assertTrue(asksToEndVisit(visitDate = today, today = today, isSummarySaved = false))
        assertFalse(asksToEndVisit(visitDate = today, today = today, isSummarySaved = true))
        assertFalse(asksToEndVisit(visitDate = yesterday, today = today, isSummarySaved = false))
    }

    @Test
    fun nextVisit_editableOnlyWhenSavedDateIsAfterToday() {
        val tomorrow = LocalDate(year = 2026, month = 11, day = 23)
        assertTrue(isNextVisitEditable(savedNextVisitDate = null, today = today))
        assertTrue(isNextVisitEditable(savedNextVisitDate = tomorrow, today = today))
        assertFalse(isNextVisitEditable(savedNextVisitDate = today, today = today))
        assertFalse(isNextVisitEditable(savedNextVisitDate = yesterday, today = today))
    }

    @Test
    fun nextVisitFields_shownOnlyWhenScheduled() {
        assertTrue(NextVisitAnswer.SCHEDULED.showsNextVisitFields)
        assertFalse(NextVisitAnswer.NONE.showsNextVisitFields)
        assertFalse(NextVisitAnswer.UNDECIDED.showsNextVisitFields)
        assertFalse(null.showsNextVisitFields)
    }

    @Test
    fun normalized_trimsTextAndDropsNextVisitUnlessScheduled() {
        val written =
            VisitSummary(
                heardExplanation = " 용량 그대로 ",
                nextVisit = NextVisitAnswer.SCHEDULED,
                nextVisitDate = nextDate,
                nextVisitTime = nextTime,
                nextVisitPrepNote = " 공복으로 오기 ",
            )

        val scheduled = written.normalized()
        assertEquals("용량 그대로", scheduled.heardExplanation)
        assertEquals("공복으로 오기", scheduled.nextVisitPrepNote)
        assertEquals(nextDate, scheduled.nextVisitDate)

        val undecided = written.copy(heardExplanation = " ", nextVisit = NextVisitAnswer.UNDECIDED).normalized()
        assertEquals(VisitSummary(nextVisit = NextVisitAnswer.UNDECIDED), undecided)
    }

    @Test
    fun nextVisitSchedule_keepsHospitalAndDiseaseWithNewDateAndPrepNote() {
        val summary =
            VisitSummary(
                nextVisit = NextVisitAnswer.SCHEDULED,
                nextVisitDate = nextDate,
                nextVisitTime = nextTime,
                nextVisitPrepNote = "공복으로 오기",
            )

        assertEquals(
            schedule.copy(date = nextDate, time = nextTime, prepNote = "공복으로 오기"),
            summary.nextVisitSchedule(schedule),
        )
        // 시각과 준비사항을 비우면 이번 진료의 값이 넘어가지 않음
        val dateOnly = summary.copy(nextVisitTime = null, nextVisitPrepNote = null).nextVisitSchedule(schedule)
        assertEquals(schedule.copy(date = nextDate, time = null, prepNote = null), dateOnly)
    }

    @Test
    fun nextVisitSchedule_isNullWithoutDateOrAnswer() {
        assertNull(VisitSummary(nextVisit = NextVisitAnswer.SCHEDULED, nextVisitPrepNote = "공복").nextVisitSchedule(schedule))
        assertNull(VisitSummary(nextVisit = NextVisitAnswer.UNDECIDED, nextVisitDate = nextDate).nextVisitSchedule(schedule))
    }
}
