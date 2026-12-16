package com.itdam.app.feature.questionnaire

import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.PresenceAnswer

/** 01-12 지금 먹는 약 화면 상태 */
internal data class CurrentMedicationUiState(
    val loadState: LoadState = LoadState.Loading,
    val presence: PresenceAnswer? = null,
    val savedPresence: PresenceAnswer? = null,
    val bundles: List<MedicationBundle> = emptyList(),
    val expandedBundleIds: Set<String> = emptySet(),
    val deletingBundleId: String? = null,
    val clearingPresence: PresenceAnswer? = null,
    val isLeaveDialogOpen: Boolean = false,
    val isSaving: Boolean = false,
) {
    /**
     * 나갈 때 확인 팝업을 띄울지, 들어올 때의 답에서 바뀌었거나 [있어요]인데 등록한 약을 모두 지웠을 때
     * 묶음 삭제는 바로 저장되지만 [있어요]만 남으면 답과 약이 맞지 않아 물음 (2026-12-16 사용자 결정)
     */
    val hasChanges: Boolean
        get() = presence != savedPresence || (presence == PresenceAnswer.YES && bundles.isEmpty())

    /** [있어요]는 등록한 묶음이 하나 이상일 때만, [없어요] · [잘 몰라요]는 바로 [다음으로]를 누를 수 있음 */
    val canGoNext: Boolean
        get() =
            loadState == LoadState.Loaded &&
                !isSaving &&
                when (presence) {
                    PresenceAnswer.YES -> bundles.isNotEmpty()
                    PresenceAnswer.NO, PresenceAnswer.NOT_SURE -> true
                    else -> false
                }

    /** [있어요]인데 등록한 약이 없을 때 [다음으로] 위에 계속 보여 줄 이유 한 줄 */
    val blockedReason: String?
        get() = if (presence == PresenceAnswer.YES && bundles.isEmpty()) MEDICATION_REQUIRED_REASON else null
}

/** 01-12에서 화면 밖으로 알리는 일 */
internal sealed interface CurrentMedicationEvent {
    /** [약 추가하기], 04-04 무슨 약인가요?로 이동 */
    data object GoToRegister : CurrentMedicationEvent

    /** [약 내용 수정], 04-05 약봉투 내용이 맞나요?로 이동 */
    data object GoToConfirm : CurrentMedicationEvent

    /** [다음으로]로 저장, 처음이면 01-13 · 수정이면 01-04로 이동 */
    data object Saved : CurrentMedicationEvent

    /** 건너뜀으로 저장, 01-04로 이동 */
    data object Skipped : CurrentMedicationEvent

    data object SaveFailed : CurrentMedicationEvent
}

// 임시 - 화면정의서에 문구 없음, 문구 확정되면 교체 (2026-12-16 사용자 결정)
private const val MEDICATION_REQUIRED_REASON = "약을 하나 이상 추가하거나 [없어요]나 [잘 몰라요]를 골라 주세요"
