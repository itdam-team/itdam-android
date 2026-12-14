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
    /** 들어올 때의 답에서 바뀌었는지, 묶음 삭제는 바로 저장되므로 답만 봄 */
    val hasChanges: Boolean
        get() = presence != savedPresence

    /** [있어요]는 묶음이 있을 때만 고를 수 있어 바로 [다음으로]를 누를 수 있고, [없어요] · [잘 몰라요]도 같음 */
    val canGoNext: Boolean
        get() =
            loadState == LoadState.Loaded &&
                !isSaving &&
                when (presence) {
                    PresenceAnswer.YES -> bundles.isNotEmpty()
                    PresenceAnswer.NO, PresenceAnswer.NOT_SURE -> true
                    else -> false
                }
}

/** 01-12에서 화면 밖으로 알리는 일 */
internal sealed interface CurrentMedicationEvent {
    /** [있어요](묶음이 없을 때)나 [약 추가하기], 04-04 무슨 약인가요?로 이동 */
    data object GoToRegister : CurrentMedicationEvent

    /** [약 내용 수정], 04-05 약봉투 내용이 맞나요?로 이동 */
    data object GoToConfirm : CurrentMedicationEvent

    /** [다음으로]로 저장, 처음이면 01-13 · 수정이면 01-04로 이동 */
    data object Saved : CurrentMedicationEvent

    /** 건너뜀으로 저장, 01-04로 이동 */
    data object Skipped : CurrentMedicationEvent

    data object SaveFailed : CurrentMedicationEvent
}
