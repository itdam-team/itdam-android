package com.itdam.app.domain.rule

import com.itdam.app.domain.model.MedicationTimeSlot
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class MedicationTimeSlotRulesTest {
    private fun slotAt(
        hour: Int,
        minute: Int,
    ): MedicationTimeSlot = medicationTimeSlotAt(LocalTime(hour = hour, minute = minute))

    @Test
    fun reminderTime_movesToThatSlot() {
        assertEquals(MedicationTimeSlot.MORNING, slotAt(hour = 12, minute = 29))
        assertEquals(MedicationTimeSlot.LUNCH, slotAt(hour = 12, minute = 30))
        assertEquals(MedicationTimeSlot.LUNCH, slotAt(hour = 18, minute = 29))
        assertEquals(MedicationTimeSlot.DINNER, slotAt(hour = 18, minute = 30))
        assertEquals(MedicationTimeSlot.DINNER, slotAt(hour = 21, minute = 59))
        assertEquals(MedicationTimeSlot.BEDTIME, slotAt(hour = 22, minute = 0))
        assertEquals(MedicationTimeSlot.BEDTIME, slotAt(hour = 23, minute = 59))
    }

    @Test
    fun beforeMorningReminder_isMorning() {
        assertEquals(MedicationTimeSlot.MORNING, slotAt(hour = 0, minute = 0))
        assertEquals(MedicationTimeSlot.MORNING, slotAt(hour = 7, minute = 59))
        assertEquals(MedicationTimeSlot.MORNING, slotAt(hour = 8, minute = 0))
    }
}
