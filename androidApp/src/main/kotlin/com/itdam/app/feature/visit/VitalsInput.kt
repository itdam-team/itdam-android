package com.itdam.app.feature.visit

import com.itdam.app.domain.model.BloodPressure
import com.itdam.app.domain.model.BloodSugar
import com.itdam.app.domain.model.BloodSugarTiming
import com.itdam.app.domain.model.VisitDisease
import com.itdam.app.domain.model.VitalsDraft
import com.itdam.app.domain.rule.VisitMemoLimits
import com.itdam.app.domain.rule.VitalsInputProblem
import com.itdam.app.domain.rule.bloodPressureProblem
import com.itdam.app.domain.rule.bloodSugarProblem
import com.itdam.app.domain.rule.limitedInput

/** 03-05 미리 적는 상태와 03-09 진료 요약의 혈압 · 혈당 칸에 적힌 글자와 고른 공복 / 식후 */
internal data class VitalsInput(
    val systolicText: String = "",
    val diastolicText: String = "",
    val bloodSugarText: String = "",
    val bloodSugarTiming: BloodSugarTiming? = null,
) {
    /** 수축기와 이완기를 둘 다 적었을 때의 혈압, 하나라도 비었으면 null */
    val bloodPressure: BloodPressure?
        get() {
            val systolic = systolicText.toIntOrNull() ?: return null
            val diastolic = diastolicText.toIntOrNull() ?: return null
            return BloodPressure(systolic = systolic, diastolic = diastolic)
        }

    /** 혈당 수치를 적었을 때의 혈당, 비었으면 null */
    val bloodSugar: BloodSugar?
        get() = bloodSugarText.toIntOrNull()?.let { BloodSugar(value = it, timing = bloodSugarTiming) }

    /** 고른 병의 수치 칸 때문에 저장할 수 없는 이유, 문제가 없으면 null, [savedBloodPressure]는 불러온 혈압 */
    fun problem(
        disease: VisitDisease?,
        savedBloodPressure: BloodPressure?,
    ): VitalsInputProblem? =
        when (disease) {
            VisitDisease.HYPERTENSION -> {
                bloodPressureProblem(
                    systolic = systolicText.toIntOrNull(),
                    diastolic = diastolicText.toIntOrNull(),
                    isSaved = savedBloodPressure != null,
                )
            }

            VisitDisease.DIABETES -> {
                bloodSugarProblem(bloodSugarText.toIntOrNull())
            }

            VisitDisease.OTHER, null -> {
                null
            }
        }

    fun withSystolic(text: String): VitalsInput = copy(systolicText = digitsInput(systolicText, text, VisitMemoLimits.SYSTOLIC_MAX))

    fun withDiastolic(text: String): VitalsInput = copy(diastolicText = digitsInput(diastolicText, text, VisitMemoLimits.DIASTOLIC_MAX))

    fun withBloodSugar(text: String): VitalsInput =
        copy(bloodSugarText = digitsInput(bloodSugarText, text, VisitMemoLimits.BLOOD_SUGAR_MAX))

    /** 공복 / 식후 칩, 고른 칩을 다시 누르면 해제 */
    fun withToggledTiming(timing: BloodSugarTiming): VitalsInput = copy(bloodSugarTiming = if (bloodSugarTiming == timing) null else timing)
}

/** 저장된 수치를 칸에 적는 글자로 바꾼 값, 저장된 수치가 없으면 빈 칸 */
internal fun vitalsInputOf(
    bloodPressure: BloodPressure?,
    bloodSugar: BloodSugar?,
): VitalsInput =
    VitalsInput(
        systolicText = bloodPressure?.systolic.toFieldText(),
        diastolicText = bloodPressure?.diastolic.toFieldText(),
        bloodSugarText = bloodSugar?.value.toFieldText(),
        bloodSugarTiming = bloodSugar?.timing,
    )

private fun Int?.toFieldText(): String = this?.toString().orEmpty()

/** 숫자만 남기고 [max]의 자릿수까지만 받음 */
private fun digitsInput(
    previous: String,
    text: String,
    max: Int,
): String = limitedInput(previous, text.filter { it.isDigit() }, max.toString().length)

/** 수치 칸에 적힌 글자를 기기에 남길 모양으로 옮김 */
internal fun VitalsInput.toDraft(): VitalsDraft =
    VitalsDraft(
        systolicText = systolicText,
        diastolicText = diastolicText,
        bloodSugarText = bloodSugarText,
        bloodSugarTiming = bloodSugarTiming,
    )

/** 적던 수치로 칸을 채움, 그사이 [disease]가 바뀌어 보이지 않는 칸은 불러온 값 그대로 둠 */
internal fun VitalsInput.restoredWith(
    draft: VitalsDraft,
    disease: VisitDisease?,
): VitalsInput =
    when (disease) {
        VisitDisease.HYPERTENSION -> copy(systolicText = draft.systolicText, diastolicText = draft.diastolicText)
        VisitDisease.DIABETES -> copy(bloodSugarText = draft.bloodSugarText, bloodSugarTiming = draft.bloodSugarTiming)
        VisitDisease.OTHER, null -> this
    }
