package com.itdam.app.feature.questionnaire

import com.itdam.app.domain.model.DiseaseRecord

/** 01-06 병별 기록 화면 상태, 카드는 병 이름으로 구분 */
internal data class DiseaseRecordUiState(
    val loadState: LoadState = LoadState.Loading,
    val records: List<DiseaseRecord> = emptyList(),
    val savedRecords: List<DiseaseRecord> = emptyList(),
    val expandedDiseases: Set<String> = emptySet(),
    val years: List<Int> = emptyList(),
    val periodPickingDisease: String? = null,
    val isLeaveDialogOpen: Boolean = false,
    val isSaving: Boolean = false,
) {
    /** 들어올 때의 기록에서 바뀐 것이 있는지, 뒤로 갈 때 나가기 확인 팝업을 띄울지 정함 */
    val hasChanges: Boolean
        get() = records != savedRecords

    /** 비워 둔 칸이 있어도 저장할 수 있음 */
    val canSave: Boolean
        get() = loadState == LoadState.Loaded && !isSaving
}

/**
 * 진단 시기 · 병원 · 치료 여부를 모두 채웠는지, 카드의 "입력 완료" · "작성 중"을 가름 (2026-12-14 사용자 결정)
 * [병원을 몰라요] 체크, 시기 모름, 잘 모르겠어요도 채운 것으로 봄
 */
internal val DiseaseRecord.isComplete: Boolean
    get() = period != null && (isHospitalUnknown || !hospitalName.isNullOrBlank()) && treatment != null

/** 01-06에서 화면 밖으로 알리는 일 */
internal sealed interface DiseaseRecordEvent {
    /** 저장, 처음이면 01-13 · 수정이면 01-04로 이동 */
    data object Saved : DiseaseRecordEvent

    data object SaveFailed : DiseaseRecordEvent
}
