package com.itdam.app.domain.rule

import com.itdam.app.domain.model.BloodPressure
import com.itdam.app.domain.model.BloodSugar
import com.itdam.app.domain.model.VisitMemo
import com.itdam.app.domain.model.VisitMemoNote
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VisitMemoRulesTest {
    @Test
    fun canAddMemoItem_untilMaxItems() {
        assertTrue(canAddMemoItem(VisitMemoLimits.MAX_ITEMS - 1))
        assertFalse(canAddMemoItem(VisitMemoLimits.MAX_ITEMS))
    }

    @Test
    fun lastRow_keepsRowAndShowsClearOnlyWithText() {
        assertTrue(removesMemoItemRow(itemCount = 2))
        assertFalse(removesMemoItemRow(itemCount = 1))
        assertTrue(isMemoItemClearVisible(itemCount = 2, text = ""))
        assertTrue(isMemoItemClearVisible(itemCount = 1, text = "질문"))
        assertFalse(isMemoItemClearVisible(itemCount = 1, text = ""))
    }

    @Test
    fun bloodPressure_bothOrNeither() {
        assertNull(bloodPressureProblem(systolic = null, diastolic = null, isSaved = false))
        assertNull(bloodPressureProblem(systolic = 128, diastolic = 78, isSaved = false))
        assertEquals(VitalsInputProblem.BLOOD_PRESSURE_INCOMPLETE, bloodPressureProblem(systolic = 128, diastolic = null, isSaved = false))
        assertEquals(VitalsInputProblem.BLOOD_PRESSURE_INCOMPLETE, bloodPressureProblem(systolic = null, diastolic = 78, isSaved = false))
    }

    @Test
    fun savedBloodPressure_canBeChangedButNotCleared() {
        assertEquals(VitalsInputProblem.BLOOD_PRESSURE_CLEARED, bloodPressureProblem(systolic = null, diastolic = null, isSaved = true))
        assertEquals(VitalsInputProblem.BLOOD_PRESSURE_INCOMPLETE, bloodPressureProblem(systolic = 128, diastolic = null, isSaved = true))
        assertNull(bloodPressureProblem(systolic = 130, diastolic = 80, isSaved = true))
    }

    @Test
    fun bloodPressure_outOfRange() {
        assertNull(
            bloodPressureProblem(systolic = VisitMemoLimits.SYSTOLIC_MIN, diastolic = VisitMemoLimits.DIASTOLIC_MAX, isSaved = false),
        )
        assertEquals(
            VitalsInputProblem.BLOOD_PRESSURE_OUT_OF_RANGE,
            bloodPressureProblem(systolic = VisitMemoLimits.SYSTOLIC_MAX + 1, diastolic = 78, isSaved = false),
        )
        assertEquals(
            VitalsInputProblem.BLOOD_PRESSURE_OUT_OF_RANGE,
            bloodPressureProblem(systolic = 128, diastolic = VisitMemoLimits.DIASTOLIC_MIN - 1, isSaved = false),
        )
    }

    @Test
    fun bloodSugar_emptyOrInRange() {
        assertNull(bloodSugarProblem(null))
        assertNull(bloodSugarProblem(VisitMemoLimits.BLOOD_SUGAR_MIN))
        assertNull(bloodSugarProblem(VisitMemoLimits.BLOOD_SUGAR_MAX))
        assertEquals(VitalsInputProblem.BLOOD_SUGAR_OUT_OF_RANGE, bloodSugarProblem(VisitMemoLimits.BLOOD_SUGAR_MAX + 1))
    }

    @Test
    fun hasWrittenItems_countsVitalsWithoutQuestionsOrNotes() {
        assertTrue(VisitMemo(bloodPressure = BloodPressure(systolic = 128, diastolic = 78)).hasWrittenItems)
        assertTrue(VisitMemo(bloodSugar = BloodSugar(value = 110)).hasWrittenItems)
        assertFalse(VisitMemo().hasWrittenItems)
    }

    @Test
    fun normalized_dropsBlankItemsAndKeepsOrderAndWrittenAt() {
        val writtenAt = LocalDateTime(year = 2026, month = 12, day = 8, hour = 16, minute = 32)
        val memo =
            VisitMemo(
                questions = listOf("  여기 아픈데 괜찮은 건가요? ", "", "혈압약은 계속 먹나요?"),
                notes = listOf(VisitMemoNote(" 약 먹고 머리 아팠음 ", writtenAt), VisitMemoNote("   ")),
            )

        val normalized = memo.normalized()

        assertEquals(listOf("여기 아픈데 괜찮은 건가요?", "혈압약은 계속 먹나요?"), normalized.questions)
        assertEquals(listOf(VisitMemoNote("약 먹고 머리 아팠음", writtenAt)), normalized.notes)
        assertTrue(normalized.hasWrittenItems)
        assertFalse(VisitMemo(questions = listOf(" ")).normalized().hasWrittenItems)
    }
}
