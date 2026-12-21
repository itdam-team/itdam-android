package com.itdam.app.feature.visit

import com.itdam.app.domain.model.BloodPressure
import com.itdam.app.domain.model.BloodSugar
import com.itdam.app.domain.model.BloodSugarTiming
import com.itdam.app.domain.model.VisitDisease
import com.itdam.app.domain.model.VisitMemo
import com.itdam.app.domain.model.VisitMemoNote
import com.itdam.app.domain.rule.VitalsInputProblem
import com.itdam.app.domain.rule.bloodPressureProblem
import com.itdam.app.domain.rule.bloodSugarProblem
import com.itdam.app.domain.rule.canAddMemoItem
import com.itdam.app.domain.rule.normalized

/**
 * 03-05 커닝페이퍼 상태
 *
 * @param isWritingAhead 미리 적는 상태인지, 아니면 진료 중 상태
 * @param hospitalText 이 진료의 병원 또는 진료과
 * @param disease 이 진료의 병, 미리 적는 상태의 수치 칸을 정함
 * @param memo 저장된 질문 · 메모 · 수치
 * @param questions 미리 적는 상태의 질문 칸, 칸마다 글자 하나
 * @param notes 미리 적는 상태의 메모 칸, 앞서 저장한 칸은 처음 저장한 시각을 그대로 들고 있음
 * @param focusTarget [+ 추가하기]로 새로 생겨 입력 커서를 둘 칸
 * @param leaveTarget 저장하지 않은 입력이 있어 "저장하지 않고 나갈까요?" 팝업을 띄운 나가기 버튼
 */
internal data class CheatSheetUiState(
    val isWritingAhead: Boolean,
    val hospitalText: String = "",
    val disease: VisitDisease? = null,
    val memo: VisitMemo = VisitMemo(),
    val questions: List<String> = emptyList(),
    val notes: List<VisitMemoNote> = emptyList(),
    val systolicText: String = "",
    val diastolicText: String = "",
    val bloodSugarText: String = "",
    val bloodSugarTiming: BloodSugarTiming? = null,
    val focusTarget: MemoItemTarget? = null,
    val leaveTarget: CheatSheetLeaveTarget? = null,
    val isLoading: Boolean = true,
    val isLoadFailed: Boolean = false,
    val isSaving: Boolean = false,
) {
    val showsBloodPressure: Boolean get() = disease == VisitDisease.HYPERTENSION
    val showsBloodSugar: Boolean get() = disease == VisitDisease.DIABETES
    val canAddQuestion: Boolean get() = canAddMemoItem(questions.size)
    val canAddNote: Boolean get() = canAddMemoItem(notes.size)

    /** 수치 칸 때문에 [저장하기]를 누를 수 없는 이유, 버튼 위에 한 줄로 표시 */
    val vitalsProblem: VitalsInputProblem?
        get() =
            when {
                showsBloodPressure -> bloodPressureProblem(systolicText.toIntOrNull(), diastolicText.toIntOrNull())
                showsBloodSugar -> bloodSugarProblem(bloodSugarText.toIntOrNull())
                else -> null
            }

    val canSave: Boolean get() = vitalsProblem == null && !isSaving

    /** 화면에 남은 칸으로 만든 저장할 값 */
    val editedMemo: VisitMemo
        get() {
            val systolic = systolicText.toIntOrNull()
            val diastolic = diastolicText.toIntOrNull()
            val bloodSugar = bloodSugarText.toIntOrNull()
            return VisitMemo(
                questions = questions,
                notes = notes,
                bloodPressure =
                    if (showsBloodPressure && systolic != null && diastolic != null) BloodPressure(systolic, diastolic) else null,
                bloodSugar = if (showsBloodSugar && bloodSugar != null) BloodSugar(bloodSugar, bloodSugarTiming) else null,
            )
        }

    /** 불러온 값과 다르게 고친 칸이 있는지, 질문 · 메모의 빈 칸과 앞뒤 공백은 저장하지 않으니 견주지 않음 */
    val hasUnsavedChanges: Boolean
        get() =
            isWritingAhead && !isLoading && !isLoadFailed &&
                (editedMemo.normalized() != memo.normalized() || hasVitalsInputChanges)

    /** 수치 칸을 불러온 값과 다르게 고쳤는지, 혈압을 하나만 적은 때처럼 [editedMemo]에 들어가지 않는 입력도 찾도록 칸의 글자로 견줌 */
    private val hasVitalsInputChanges: Boolean
        get() =
            systolicText != memo.systolicText ||
                diastolicText != memo.diastolicText ||
                bloodSugarText != memo.bloodSugarText ||
                bloodSugarTiming != memo.bloodSugar?.timing
}

/** 저장된 수치를 칸에 적는 글자로 바꾼 값, 저장된 수치가 없으면 빈 글자 */
internal val VisitMemo.systolicText: String get() = bloodPressure?.systolic.toFieldText()
internal val VisitMemo.diastolicText: String get() = bloodPressure?.diastolic.toFieldText()
internal val VisitMemo.bloodSugarText: String get() = bloodSugar?.value.toFieldText()

private fun Int?.toFieldText(): String = this?.toString().orEmpty()

/** 질문 · 메모 구역 */
internal enum class MemoSection { QUESTION, NOTE }

/** 구역 안의 칸 하나 */
internal data class MemoItemTarget(
    val section: MemoSection,
    val index: Int,
)

/** 미리 적는 상태에서 화면을 나가는 버튼 */
internal enum class CheatSheetLeaveTarget {
    /** [뒤로] · 시스템 뒤로 가기, 들어온 화면으로 이동 */
    BACK,

    /** [×], 진료 흐름을 닫고 홈 */
    CLOSE,
}

/** 미리 적는 상태에서 화면 밖으로 알리는 일 */
internal sealed interface CheatSheetEvent {
    /** [저장하기]가 저장됨, 홈으로 이동 */
    data object Saved : CheatSheetEvent

    /** 저장에 실패해 이 화면에 머물고 "저장하지 못했어요" 토스트 표시 */
    data object SaveFailed : CheatSheetEvent
}
