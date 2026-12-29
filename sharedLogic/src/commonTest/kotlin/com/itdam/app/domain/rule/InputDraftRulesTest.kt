package com.itdam.app.domain.rule

import com.itdam.app.domain.model.MedicationChange
import com.itdam.app.domain.model.NextVisitAnswer
import com.itdam.app.domain.model.VisitDisease
import com.itdam.app.domain.model.VisitMemoDraft
import com.itdam.app.domain.model.VisitMemoInput
import com.itdam.app.domain.model.VisitSummaryDraft
import com.itdam.app.domain.model.VisitSummaryInput
import com.itdam.app.domain.model.VitalsDraft
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

/** 진료 내용은 모두 가상 값 */
class InputDraftRulesTest {
    private val loaded =
        VisitSummaryInput(
            vitals = VitalsDraft(systolicText = "120", diastolicText = "80"),
            heardExplanation = "",
            medicationChange = null,
            nextVisit = NextVisitAnswer.SCHEDULED,
            nextVisitDate = LocalDate(2026, 12, 1),
            nextVisitTime = null,
            nextVisitPrepNote = "가상 준비사항",
        )

    private fun resumed(
        input: VisitSummaryInput,
        current: VisitSummaryInput,
        disease: VisitDisease? = VisitDisease.HYPERTENSION,
    ) = VisitSummaryDraft(visitId = "1", input = input, loaded = loaded).resumedFrom(current, disease)

    @Test
    fun uneditedFields_followCurrentValues() {
        val current =
            loaded.copy(
                vitals = VitalsDraft(systolicText = "145", diastolicText = "95"),
                nextVisitDate = LocalDate(2026, 12, 9),
                nextVisitPrepNote = "고친 준비사항",
            )

        val input = loaded.copy(heardExplanation = "가상 설명")

        assertEquals(current.copy(heardExplanation = "가상 설명"), resumed(input, current))
    }

    @Test
    fun deletedNextVisit_doesNotComeBack() {
        val current = loaded.copy(nextVisitDate = null)

        assertEquals(null, resumed(loaded.copy(medicationChange = MedicationChange.SAME), current).nextVisitDate)
    }

    @Test
    fun editedFields_winOverCurrentValues() {
        val input = loaded.copy(vitals = VitalsDraft(systolicText = "128", diastolicText = "80"), nextVisitDate = LocalDate(2026, 12, 5))
        val current =
            loaded.copy(vitals = VitalsDraft(systolicText = "145", diastolicText = "95"), nextVisitDate = LocalDate(2026, 12, 9))

        val resumed = resumed(input, current)

        // 혈압은 한 번에 잰 값이라 하나만 고쳤어도 함께 채움
        assertEquals(VitalsDraft(systolicText = "128", diastolicText = "80"), resumed.vitals)
        assertEquals(LocalDate(2026, 12, 5), resumed.nextVisitDate)
        assertEquals(current.vitals, resumed(input, current, disease = VisitDisease.DIABETES).vitals)
    }

    @Test
    fun memo_keepsSectionsApart() {
        val loaded = VisitMemoInput(questions = listOf(""), notes = emptyList(), vitals = VitalsDraft())
        val draft = VisitMemoDraft(visitId = "1", input = loaded.copy(questions = listOf("적던 질문")), loaded = loaded)
        val current = loaded.copy(questions = listOf("저장된 질문"), vitals = VitalsDraft(bloodSugarText = "110"))

        assertEquals(current.copy(questions = listOf("적던 질문")), draft.resumedFrom(current, VisitDisease.DIABETES))
    }
}
