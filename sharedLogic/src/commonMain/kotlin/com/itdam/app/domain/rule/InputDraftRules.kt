package com.itdam.app.domain.rule

import com.itdam.app.domain.model.VisitDisease
import com.itdam.app.domain.model.VisitMemoDraft
import com.itdam.app.domain.model.VisitMemoInput
import com.itdam.app.domain.model.VisitSummaryDraft
import com.itdam.app.domain.model.VisitSummaryInput
import com.itdam.app.domain.model.VitalsDraft

/**
 * 03-05를 다시 열 때 채울 값, 직접 고친 칸은 적던 값이고 나머지는 지금 저장된 [current]
 * 그사이 다른 화면이나 기기에서 고친 값을 옛 값으로 덮지 않게 함
 *
 * @param disease 이 진료의 병, 그사이 바뀌어 보이지 않게 된 수치 칸은 [current] 그대로
 */
public fun VisitMemoDraft.resumedFrom(
    current: VisitMemoInput,
    disease: VisitDisease?,
): VisitMemoInput =
    VisitMemoInput(
        questions = edited(input.questions, loaded.questions, current.questions),
        notes = edited(input.notes, loaded.notes, current.notes),
        vitals = resumedVitals(input.vitals, loaded.vitals, current.vitals, disease),
    )

/** 03-09를 다시 열 때 채울 값, 고르는 기준은 03-05와 같고 다음 예약도 칸마다 따로 봄 */
public fun VisitSummaryDraft.resumedFrom(
    current: VisitSummaryInput,
    disease: VisitDisease?,
): VisitSummaryInput =
    VisitSummaryInput(
        vitals = resumedVitals(input.vitals, loaded.vitals, current.vitals, disease),
        heardExplanation = edited(input.heardExplanation, loaded.heardExplanation, current.heardExplanation),
        medicationChange = edited(input.medicationChange, loaded.medicationChange, current.medicationChange),
        nextVisit = edited(input.nextVisit, loaded.nextVisit, current.nextVisit),
        nextVisitDate = edited(input.nextVisitDate, loaded.nextVisitDate, current.nextVisitDate),
        nextVisitTime = edited(input.nextVisitTime, loaded.nextVisitTime, current.nextVisitTime),
        nextVisitPrepNote = edited(input.nextVisitPrepNote, loaded.nextVisitPrepNote, current.nextVisitPrepNote),
    )

// 혈압은 수축기와 이완기가 한 번에 잰 값이라 함께 보고, 혈당도 잰 때와 함께 봄
private fun resumedVitals(
    input: VitalsDraft,
    loaded: VitalsDraft,
    current: VitalsDraft,
    disease: VisitDisease?,
): VitalsDraft {
    val isBloodPressureEdited = input.systolicText != loaded.systolicText || input.diastolicText != loaded.diastolicText
    val isBloodSugarEdited = input.bloodSugarText != loaded.bloodSugarText || input.bloodSugarTiming != loaded.bloodSugarTiming
    return when {
        disease == VisitDisease.HYPERTENSION && isBloodPressureEdited -> {
            current.copy(systolicText = input.systolicText, diastolicText = input.diastolicText)
        }

        disease == VisitDisease.DIABETES && isBloodSugarEdited -> {
            current.copy(bloodSugarText = input.bloodSugarText, bloodSugarTiming = input.bloodSugarTiming)
        }

        else -> {
            current
        }
    }
}

private fun <T> edited(
    input: T,
    loaded: T,
    current: T,
): T = if (input != loaded) input else current
