package com.itdam.app.domain.rule

import com.itdam.app.domain.model.VisitDisease
import com.itdam.app.domain.model.VisitSchedule
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VisitScheduleRulesTest {
    private val today = LocalDate(year = 2026, month = 11, day = 20)
    private val yesterday = LocalDate(year = 2026, month = 11, day = 19)
    private val tomorrow = LocalDate(year = 2026, month = 11, day = 21)

    @Test
    fun selectableVisitDate_todayAndLater() {
        assertTrue(isSelectableVisitDate(today, today))
        assertTrue(isSelectableVisitDate(tomorrow, today))
        assertFalse(isSelectableVisitDate(yesterday, today))
    }

    @Test
    fun canSave_needsHospitalTextAndDate() {
        assertTrue(canSaveVisitSchedule(hospitalText = "예시내과", date = today, today = today))
        assertFalse(canSaveVisitSchedule(hospitalText = "", date = today, today = today))
        assertFalse(canSaveVisitSchedule(hospitalText = "   ", date = today, today = today))
        assertFalse(canSaveVisitSchedule(hospitalText = "예시내과", date = null, today = today))
    }

    @Test
    fun canSave_falseForPastDate() {
        assertFalse(canSaveVisitSchedule(hospitalText = "예시내과", date = yesterday, today = today))
    }

    @Test
    fun normalized_trimsAndDropsBlankText() {
        val schedule =
            VisitSchedule(
                hospitalText = "  예시내과 ",
                date = tomorrow,
                disease = VisitDisease.OTHER,
                customDiseaseName = "   ",
                prepNote = " ",
            ).normalized()

        assertEquals("예시내과", schedule.hospitalText)
        assertNull(schedule.customDiseaseName)
        assertNull(schedule.prepNote)
    }

    @Test
    fun normalized_keepsCustomDiseaseNameOnlyForOther() {
        val other = VisitSchedule(hospitalText = "예시내과", date = tomorrow, disease = VisitDisease.OTHER, customDiseaseName = " 위염 ")
        val hypertension = other.copy(disease = VisitDisease.HYPERTENSION)
        val none = other.copy(disease = null)

        assertEquals("위염", other.normalized().customDiseaseName)
        assertNull(hypertension.normalized().customDiseaseName)
        assertNull(none.normalized().customDiseaseName)
    }

    @Test
    fun timeSlots_from8To19Every30Minutes() {
        assertEquals(TIME_SLOT_COUNT, visitTimeSlots.size)
        assertEquals(LocalTime(hour = 8, minute = 0), visitTimeSlots.first())
        assertEquals(LocalTime(hour = 8, minute = 30), visitTimeSlots[1])
        assertEquals(LocalTime(hour = 19, minute = 0), visitTimeSlots.last())
    }

    private companion object {
        const val TIME_SLOT_COUNT = 23
    }
}
