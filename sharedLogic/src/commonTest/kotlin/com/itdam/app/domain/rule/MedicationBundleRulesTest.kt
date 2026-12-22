package com.itdam.app.domain.rule

import com.itdam.app.domain.model.Medication
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationInput
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.MedicationTiming
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MedicationBundleRulesTest {
    private val daily = MedicationInput(name = "가상약A정", dose = "1정", timeSlots = setOf(MedicationTimeSlot.MORNING), days = 7)
    private val asNeeded = MedicationInput(name = "예시진통정", dose = "1정", timeSlots = setOf(MedicationTimeSlot.AS_NEEDED))

    @Test
    fun saveBlock_needsMedicationThenNotificationAnswer() {
        assertEquals(MedicationBundleSaveBlock.NO_MEDICATION, medicationBundleSaveBlock("감기약", emptyList(), isNotificationEnabled = true))
        assertEquals(MedicationBundleSaveBlock.NOTIFICATION_NOT_ANSWERED, medicationBundleSaveBlock("감기약", listOf(daily), null))
        assertNull(medicationBundleSaveBlock("감기약", listOf(daily), isNotificationEnabled = false))
    }

    @Test
    fun saveBlock_needsBundleNameFirst() {
        assertEquals(MedicationBundleSaveBlock.NO_NAME, medicationBundleSaveBlock(" ", listOf(daily), isNotificationEnabled = true))
    }

    @Test
    fun asNeededOnlyBundle_doesNotAskNotification() {
        assertFalse(asksMedicationNotification(listOf(asNeeded)))
        assertNull(medicationBundleSaveBlock("감기약", listOf(asNeeded), isNotificationEnabled = null))
        assertTrue(asksMedicationNotification(listOf(asNeeded, daily)))
        assertTrue(asksMedicationNotification(emptyList()))
    }

    @Test
    fun summary_keepsTimesAndDaysOnlyWhenAllSame() {
        val threeTimes = setOf(MedicationTimeSlot.MORNING, MedicationTimeSlot.LUNCH, MedicationTimeSlot.DINNER)

        val same = bundle(medication(threeTimes, days = 7), medication(threeTimes, days = 7)).summary
        assertEquals(3, same.timesPerDay)
        assertEquals(7, same.days)

        val differentDays = bundle(medication(threeTimes, days = 7), medication(threeTimes, days = null)).summary
        assertEquals(3, differentDays.timesPerDay)
        assertNull(differentDays.days)

        val withAsNeeded = bundle(medication(threeTimes, days = 7), medication(setOf(MedicationTimeSlot.AS_NEEDED), days = null)).summary
        assertNull(withAsNeeded.timesPerDay)
        assertNull(withAsNeeded.days)
    }

    @Test
    fun summary_collectsTimingsAndTimeSlotsInOrder() {
        val summary =
            bundle(
                medication(setOf(MedicationTimeSlot.DINNER, MedicationTimeSlot.MORNING), days = 7, timing = MedicationTiming.AFTER_MEAL),
                medication(setOf(MedicationTimeSlot.MORNING), days = null, timing = MedicationTiming.BEFORE_MEAL),
                medication(setOf(MedicationTimeSlot.MORNING), days = null),
            ).summary

        assertEquals(listOf(MedicationTiming.BEFORE_MEAL, MedicationTiming.AFTER_MEAL), summary.timings)
        assertEquals(listOf(MedicationTimeSlot.MORNING, MedicationTimeSlot.DINNER), summary.timeSlots)
    }

    private fun medication(
        timeSlots: Set<MedicationTimeSlot>,
        days: Int?,
        timing: MedicationTiming? = null,
    ) = Medication(id = "a", name = "가상약A정", dose = "1정", timeSlots = timeSlots, timing = timing, days = days)

    private fun bundle(vararg medications: Medication) =
        MedicationBundle(
            id = "bundle",
            name = "감기약",
            startDate = LocalDate(2026, 11, 20),
            isNotificationEnabled = true,
            medications = medications.toList(),
        )
}
