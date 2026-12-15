package com.itdam.app.feature.questionnaire

import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.QuestionnaireItem

/** 01-05 진단받은 병 화면 상태 */
internal data class DiagnosedDiseaseUiState(
    val loadState: LoadState = LoadState.Loading,
    val answer: DiagnosedDiseaseAnswer = DiagnosedDiseaseAnswer(),
    val savedAnswer: DiagnosedDiseaseAnswer = DiagnosedDiseaseAnswer(),
    val isAddSheetOpen: Boolean = false,
    val newDiseaseName: String = "",
    val isLeaveDialogOpen: Boolean = false,
    val isSaving: Boolean = false,
) {
    /** 칩으로 보여 줄 병 이름, 목록의 병 뒤에 직접 적은 병을 붙임 */
    val diseaseOptions: List<String>
        get() = PresetDiseases + answer.customDiseases

    /** 들어올 때의 답에서 바뀐 것이 있는지, 뒤로 갈 때 나가기 확인 팝업을 띄울지 정함 */
    val hasChanges: Boolean
        get() = answer != savedAnswer

    /** [있어요]면 병을 하나 이상 골라야 하고, [없어요]면 바로 [다음으로]를 누를 수 있음 */
    val canGoNext: Boolean
        get() =
            loadState == LoadState.Loaded &&
                !isSaving &&
                when (answer.presence) {
                    PresenceAnswer.YES -> answer.selectedDiseases.isNotEmpty()
                    PresenceAnswer.NO -> true
                    else -> false
                }

    /** 직접 입력 시트의 [추가하기]는 병명을 적었을 때만 켬 */
    val canAddDisease: Boolean
        get() = newDiseaseName.isNotBlank()
}

/** 01-05에서 고른 답, [customDiseases]는 [+]로 직접 넣은 병 */
internal data class DiagnosedDiseaseAnswer(
    val presence: PresenceAnswer? = null,
    val customDiseases: List<String> = emptyList(),
    val selectedDiseases: Set<String> = emptySet(),
)

/** 문진 항목 화면이 답을 불러오는 상태 */
internal enum class LoadState { Loading, LoadFailed, Loaded }

/** 01-05에서 화면 밖으로 알리는 일 */
internal sealed interface DiagnosedDiseaseEvent {
    /** [있어요]로 저장, 01-06 병별 기록으로 이동 */
    data object GoToRecords : DiagnosedDiseaseEvent

    /** [없어요]로 저장, 처음이면 01-13 · 수정이면 01-04로 이동 */
    data object Finished : DiagnosedDiseaseEvent

    /** 건너뜀으로 저장, [nextItem]이 없으면 01-04로 이동 */
    data class Skipped(
        val nextItem: QuestionnaireItem?,
    ) : DiagnosedDiseaseEvent

    data object SaveFailed : DiagnosedDiseaseEvent
}

/**
 * 01-05 병명 칩 목록, 그림의 순서대로 둠
 * 임시 - 병명 목록 확정되면 교체 (2026-12-14 사용자 결정)
 */
internal val PresetDiseases: List<String> =
    listOf("고혈압", "당뇨병", "이상지질혈증", "심부전", "심근경색", "부정맥", "천식", "COPD", "폐렴", "신부전", "뇌졸중")
