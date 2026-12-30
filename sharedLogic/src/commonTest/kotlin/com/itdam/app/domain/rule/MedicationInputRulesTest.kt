package com.itdam.app.domain.rule

import com.itdam.app.domain.model.DrugCandidate
import com.itdam.app.domain.model.MedicationField
import com.itdam.app.domain.model.MedicationInput
import com.itdam.app.domain.model.MedicationStorage
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.MedicationTiming
import com.itdam.app.domain.model.ReadMedication
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MedicationInputRulesTest {
    private val startDate = LocalDate(2026, 11, 20)
    private val filled =
        MedicationDraft(name = "가상약A정", dose = "1정", timeSlots = setOf(MedicationTimeSlot.MORNING), days = 7)

    @Test
    fun endDate_countsStartDateAsFirstDay() {
        assertEquals(LocalDate(2026, 11, 26), filled.endDate(startDate))
        assertEquals(startDate, filled.copy(days = 1).endDate(startDate))
    }

    @Test
    fun endDate_isNullWhenDaysMissingOrDisabled() {
        assertNull(filled.copy(days = null).endDate(startDate))
        assertNull(filled.copy(days = 0).endDate(startDate))
        assertNull(filled.copy(isContinuous = true).endDate(startDate))
        assertNull(filled.toggleTimeSlot(MedicationTimeSlot.AS_NEEDED).endDate(startDate))
    }

    @Test
    fun chosenDrug_isKeptUntilNameChanges() {
        val candidate = DrugCandidate(code = "200000000", name = "가상약B정", imageUrl = "https://example.invalid/img/1")
        val chosen = filled.withCandidate(candidate)
        assertEquals(filled.copy(name = "가상약B정", drugCode = candidate.code, imageUrl = candidate.imageUrl), chosen)
        assertEquals(candidate.code, chosen.toInput().drugCode)
        // 저장된 약을 다시 열어도 고른 약을 유지
        assertEquals(chosen, chosen.toInput().toDraft())
        assertEquals(chosen, chosen.withName("가상약B정"))

        val edited = chosen.withName("가상약C정")
        assertEquals("가상약C정", edited.name)
        assertNull(edited.drugCode)
        assertNull(edited.imageUrl)
    }

    @Test
    fun chosenDrugName_isCutAtMaxLength() {
        val longName = "가".repeat(MedicationLimits.NAME_MAX_LENGTH + 1)
        val chosen = filled.withCandidate(DrugCandidate(code = "1", name = longName, imageUrl = null))
        assertEquals(MedicationLimits.NAME_MAX_LENGTH, chosen.name.length)
    }

    @Test
    fun asNeededAndOtherTimeSlots_areExclusive() {
        val twice = filled.toggleTimeSlot(MedicationTimeSlot.DINNER)
        assertEquals(setOf(MedicationTimeSlot.MORNING, MedicationTimeSlot.DINNER), twice.timeSlots)

        val asNeeded = twice.toggleTimeSlot(MedicationTimeSlot.AS_NEEDED)
        assertEquals(setOf(MedicationTimeSlot.AS_NEEDED), asNeeded.timeSlots)

        assertEquals(setOf(MedicationTimeSlot.LUNCH), asNeeded.toggleTimeSlot(MedicationTimeSlot.LUNCH).timeSlots)
    }

    @Test
    fun daysWrittenBeforeAsNeeded_comeBack() {
        val asNeeded = filled.toggleTimeSlot(MedicationTimeSlot.AS_NEEDED)
        assertFalse(asNeeded.isDaysEnabled)
        assertFalse(asNeeded.isContinuousEnabled)
        assertNull(asNeeded.toInput().days)

        assertEquals(7, asNeeded.toggleTimeSlot(MedicationTimeSlot.MORNING).toInput().days)
    }

    @Test
    fun isComplete_needsNameDoseTimeSlotAndDays() {
        assertTrue(filled.isComplete)
        assertFalse(filled.copy(name = " ").isComplete)
        assertFalse(filled.copy(dose = "").isComplete)
        assertFalse(filled.copy(timeSlots = emptySet()).isComplete)
        assertFalse(filled.copy(days = null).isComplete)
        assertFalse(filled.copy(days = MedicationLimits.MAX_DAYS + 1).isComplete)
        assertTrue(filled.copy(days = null, isContinuous = true).isComplete)
        assertTrue(filled.copy(days = null, timeSlots = setOf(MedicationTimeSlot.AS_NEEDED)).isComplete)
    }

    @Test
    fun tappingChosenTimingOrStorageAgain_clearsIt() {
        val chosen = filled.toggleTiming(MedicationTiming.AFTER_MEAL).toggleStorage(MedicationStorage.ROOM_TEMPERATURE)
        assertEquals(MedicationTiming.AFTER_MEAL, chosen.timing)
        assertEquals(MedicationStorage.ROOM_TEMPERATURE, chosen.storage)

        val cleared = chosen.toggleTiming(MedicationTiming.AFTER_MEAL).toggleStorage(MedicationStorage.ROOM_TEMPERATURE)
        assertNull(cleared.timing)
        assertNull(cleared.storage)
    }

    @Test
    fun toInput_trimsTextAndDropsEmptyCaution() {
        val input = filled.copy(name = " 가상약A정 ", dose = " 1정", caution = "  ").toInput()

        assertEquals("가상약A정", input.name)
        assertEquals("1정", input.dose)
        assertNull(input.caution)
    }

    @Test
    fun toDraft_restoresInput() {
        val continuous = MedicationInput(name = "가상약B정", dose = "1정", timeSlots = setOf(MedicationTimeSlot.MORNING), caution = "식후에")
        assertTrue(continuous.toDraft().isContinuous)
        assertEquals(continuous, continuous.toDraft().toInput())

        val asNeeded = continuous.copy(timeSlots = setOf(MedicationTimeSlot.AS_NEEDED))
        assertFalse(asNeeded.toDraft().isContinuous)
        assertEquals(asNeeded, asNeeded.toDraft().toInput())
    }

    @Test
    fun unreadFields_stayMarkedUntilFilled() {
        val read =
            ReadMedication(
                name = "가상약Q정",
                dose = "1정",
                needsCheck = setOf(MedicationField.TIME_SLOTS, MedicationField.DAYS),
                timingText = "식사와 함께",
            ).toDraft()

        assertTrue(read.isUnread(MedicationField.TIME_SLOTS))
        assertTrue(read.isUnread(MedicationField.DAYS))
        assertFalse(read.isUnread(MedicationField.NAME))
        assertFalse(read.isComplete)
        assertEquals("식사와 함께", read.timingText)

        val filled = read.toggleTimeSlot(MedicationTimeSlot.DINNER)
        assertFalse(filled.isUnread(MedicationField.TIME_SLOTS))
        // 필요할 때 먹는 약이면 투약일수를 적지 않아도 됨
        assertFalse(read.toggleTimeSlot(MedicationTimeSlot.AS_NEEDED).isUnread(MedicationField.DAYS))
    }
}
