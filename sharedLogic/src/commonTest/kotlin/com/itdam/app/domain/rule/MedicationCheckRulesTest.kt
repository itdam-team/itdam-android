package com.itdam.app.domain.rule

import com.itdam.app.domain.model.DailyMedicationChecks
import com.itdam.app.domain.model.DailyMedicationProgress
import com.itdam.app.domain.model.MedicationCheckChange
import com.itdam.app.domain.model.MedicationCheckKey
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.ScheduledBundle
import com.itdam.app.domain.model.ScheduledMedication
import com.itdam.app.domain.model.TimeSlotMedications
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MedicationCheckRulesTest {
    private val slot = MedicationTimeSlot.MORNING

    @Test
    fun bundle_isCheckedOnlyWhenAllDailyMedicationsChecked() {
        assertTrue(bundle("b", daily("a", checked = true), daily("b", checked = true)).isChecked)
        assertFalse(bundle("b", daily("a", checked = true), daily("b")).isChecked)
    }

    @Test
    fun bundle_ignoresAsNeededMedicationsForCircle() {
        assertTrue(bundle("b", daily("a", checked = true), asNeeded("x")).isChecked)
    }

    @Test
    fun asNeededOnlyBundle_usesItsAsNeededMedicationsForCircle() {
        assertFalse(bundle("b", asNeeded("x")).isChecked)
        assertTrue(bundle("b", asNeeded("x", checked = true)).isChecked)
    }

    @Test
    fun timeSlot_isCheckedOnlyWhenAllBundlesChecked() {
        val checked = bundle("b1", daily("a", checked = true))
        val partial = bundle("b2", daily("b", checked = true), daily("c"))

        assertTrue(TimeSlotMedications(slot, listOf(checked)).isChecked)
        assertFalse(TimeSlotMedications(slot, listOf(checked, partial)).isChecked)
    }

    @Test
    fun bundleTap_checksDailyMedicationsWithoutPopupWhenNoAsNeeded() {
        val plan = planBundleTap(slot, bundle("b", daily("a"), daily("b")))

        assertTrue(plan.checked)
        assertEquals(listOf("a", "b"), plan.keys.map { it.medicationId })
        assertTrue(plan.confirmations.isEmpty())
    }

    @Test
    fun bundleTap_asksBeforeSavingWhenAsNeededIncluded() {
        val plan = planBundleTap(slot, bundle("b", daily("a"), asNeeded("x")))

        assertTrue(plan.keys.isEmpty())
        assertEquals(
            listOf("x"),
            plan.confirmations
                .single()
                .asNeededMedications
                .map { it.id },
        )
    }

    @Test
    fun bundleTap_skipsPopupWhenAsNeededAlreadyChecked() {
        val plan = planBundleTap(slot, bundle("b", daily("a"), asNeeded("x", checked = true)))

        assertEquals(listOf("a"), plan.keys.map { it.medicationId })
        assertTrue(plan.confirmations.isEmpty())
    }

    @Test
    fun bundleTap_checksAsNeededOnlyBundleWithoutPopup() {
        val plan = planBundleTap(slot, bundle("b", asNeeded("x")))

        assertEquals(listOf("x"), plan.keys.map { it.medicationId })
        assertTrue(plan.confirmations.isEmpty())
    }

    @Test
    fun bundleTap_uncheckReleasesDailyOnlyAndKeepsAsNeeded() {
        val plan = planBundleTap(slot, bundle("b", daily("a", checked = true), asNeeded("x", checked = true)))

        assertFalse(plan.checked)
        assertEquals(listOf("a"), plan.keys.map { it.medicationId })
        assertTrue(plan.confirmations.isEmpty())
    }

    @Test
    fun confirmation_savesDailyOnlyWhenNotTakenAndBothWhenTaken() {
        val confirmation = planBundleTap(slot, bundle("b", daily("a"), asNeeded("x"))).confirmations.single()

        assertEquals(listOf("a"), confirmation.keysToCheck(AsNeededAnswer.NOT_TAKEN).map { it.medicationId })
        assertEquals(listOf("a", "x"), confirmation.keysToCheck(AsNeededAnswer.TAKEN).map { it.medicationId })
    }

    @Test
    fun asNeededMedication_isCheckedOncePerDayWhicheverTimeSlotIsTapped() {
        assertEquals(MedicationTimeSlot.AS_NEEDED, asNeeded("x").checkKey(slot, "b").timeSlot)
        assertEquals(slot, daily("a").checkKey(slot, "b").timeSlot)
    }

    @Test
    fun timeSlotTap_savesPlainBundlesAndAsksPerAsNeededBundle() {
        val plain = bundle("plain", daily("a"))
        val withAsNeeded1 = bundle("n1", daily("b"), asNeeded("x"))
        val withAsNeeded2 = bundle("n2", daily("c"), asNeeded("y"))
        val alreadyChecked = bundle("done", daily("d", checked = true), asNeeded("z"))

        val plan = planTimeSlotTap(TimeSlotMedications(slot, listOf(plain, withAsNeeded1, withAsNeeded2, alreadyChecked)))

        assertTrue(plan.checked)
        assertEquals(listOf("a"), plan.keys.map { it.medicationId })
        assertEquals(listOf("n1", "n2"), plan.confirmations.map { it.bundleId })
    }

    @Test
    fun timeSlotTap_uncheckReleasesDailyMedicationsOfAllBundles() {
        val plan =
            planTimeSlotTap(
                TimeSlotMedications(
                    slot,
                    listOf(
                        bundle("b1", daily("a", checked = true), asNeeded("x", checked = true)),
                        bundle("b2", daily("b", checked = true)),
                    ),
                ),
            )

        assertFalse(plan.checked)
        assertEquals(listOf("a", "b"), plan.keys.map { it.medicationId })
        assertTrue(plan.confirmations.isEmpty())
    }

    @Test
    fun pendingChanges_updateChecksAndProgressInOrder() {
        val date = LocalDate(2026, 11, 22)
        val bundle = bundle("b", daily("a"), daily("c", checked = true), asNeeded("x"))
        val checks =
            DailyMedicationChecks(
                date = date,
                timeSlots =
                    listOf(
                        TimeSlotMedications(MedicationTimeSlot.MORNING, listOf(bundle)),
                        TimeSlotMedications(MedicationTimeSlot.DINNER, listOf(bundle)),
                    ),
                progress = DailyMedicationProgress(date, plannedCount = 4, checkedCount = 2),
                hasRegisteredMedication = true,
            )

        fun change(
            id: String,
            checked: Boolean,
            timeSlot: MedicationTimeSlot = MedicationTimeSlot.MORNING,
            on: LocalDate = date,
        ) = MedicationCheckChange(on, listOf(MedicationCheckKey(timeSlot, "b", id)), checked)

        fun DailyMedicationChecks.checkedIn(slotIndex: Int) =
            timeSlots[slotIndex]
                .bundles
                .single()
                .medications
                .filter { it.isChecked }
                .map { it.id }

        val changed =
            checks.withChanges(
                listOf(
                    change("a", checked = true),
                    change("c", checked = false),
                    change("c", checked = true),
                    change("c", checked = false),
                    change("x", checked = true, timeSlot = MedicationTimeSlot.AS_NEEDED),
                    change("a", checked = true, timeSlot = MedicationTimeSlot.DINNER, on = LocalDate(2026, 11, 21)),
                ),
            )

        // 필요할 때 먹는 약은 모든 시간대에 함께 체크되고 진행도에는 세지 않음
        assertEquals(listOf("a", "x"), changed.checkedIn(0))
        assertEquals(listOf("c", "x"), changed.checkedIn(1))
        assertEquals(2, changed.progress.checkedCount)
        assertEquals(checks, checks.withChanges(emptyList()))
    }

    @Test
    fun editable_onlyPastAndToday() {
        val today = LocalDate(2026, 11, 22)

        assertTrue(isCheckEditable(LocalDate(2026, 11, 21), today))
        assertTrue(isCheckEditable(today, today))
        assertFalse(isCheckEditable(LocalDate(2026, 11, 23), today))
    }

    @Test
    fun progress_fillsByCheckedRatioAndEmptyWhenNothingPlanned() {
        val date = LocalDate(2026, 11, 22)

        assertEquals(0.5f, DailyMedicationProgress(date, plannedCount = 4, checkedCount = 2).filledFraction)
        assertEquals(0f, DailyMedicationProgress(date, plannedCount = 0, checkedCount = 0).filledFraction)
    }

    private fun bundle(
        id: String,
        vararg medications: ScheduledMedication,
    ) = ScheduledBundle(id = id, name = "묶음 $id", timings = emptyList(), medications = medications.toList())

    private fun daily(
        id: String,
        checked: Boolean = false,
    ) = medication(id, isAsNeeded = false, checked = checked)

    private fun asNeeded(
        id: String,
        checked: Boolean = false,
    ) = medication(id, isAsNeeded = true, checked = checked)

    private fun medication(
        id: String,
        isAsNeeded: Boolean,
        checked: Boolean,
    ) = ScheduledMedication(
        id = id,
        name = "가상약 $id",
        dose = "1정",
        isAsNeeded = isAsNeeded,
        isChecked = checked,
    )
}
