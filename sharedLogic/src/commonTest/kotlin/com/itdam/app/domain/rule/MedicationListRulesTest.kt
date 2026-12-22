package com.itdam.app.domain.rule

import com.itdam.app.domain.model.Medication
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationTimeSlot
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MedicationListRulesTest {
    // 12월 15일부터 7일분이면 12월 21일이 끝나는 날
    private val startDate = LocalDate(2026, 12, 15)
    private val today = LocalDate(2026, 12, 22)

    private fun medication(
        id: String,
        days: Int? = null,
        slot: MedicationTimeSlot = MedicationTimeSlot.MORNING,
    ) = Medication(id = id, name = "가상약$id", dose = "1정", timeSlots = setOf(slot), days = days)

    private fun bundle(
        id: String,
        vararg medications: Medication,
    ) = MedicationBundle(id = id, name = id, startDate = startDate, isNotificationEnabled = true, medications = medications.toList())

    @Test
    fun medication_endsFromTheDayAfterEndDate() {
        val sevenDays = medication("a", days = 7)

        assertFalse(sevenDays.isEndedOn(LocalDate(2026, 12, 21), startDate))
        assertTrue(sevenDays.isEndedOn(today, startDate))
        assertFalse(medication("b").isEndedOn(today, startDate))
        assertFalse(medication("c", slot = MedicationTimeSlot.AS_NEEDED).isEndedOn(today, startDate))
    }

    @Test
    fun bundleWithAllEnded_movesToEndedSection() {
        val ended = bundle("끝남", medication("a", days = 3), medication("b", days = 7))
        val current = bundle("먹는 중", medication("c"))

        val list = medicationList(listOf(ended, current), today)

        assertEquals(listOf(current), list.current)
        assertEquals(listOf(ended), list.ended)
        assertEquals(1, list.medicationCount)
    }

    @Test
    fun bundleWithSomeEnded_staysAndPutsEndedLast() {
        val mixed = bundle("섞임", medication("a", days = 7), medication("b", days = 30), medication("c"))

        val list = medicationList(listOf(mixed), today)

        assertEquals(
            listOf("b", "c", "a"),
            list.current
                .single()
                .medications
                .map { it.id },
        )
        assertTrue(list.ended.isEmpty())
        assertEquals(2, list.medicationCount)
    }
}
