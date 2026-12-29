package com.itdam.app.feature.questionnaire

import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.rule.medicationList
import kotlinx.datetime.LocalDate

/**
 * 01-12 지금 먹는 약 화면 상태
 *
 * @param hadBundles 이 화면을 여는 동안 등록한 약이 있었는지, 모두 지웠을 때와 처음부터 없을 때를 가름
 * @param today 끝난 약을 가르는 오늘, 불러오기 전이면 null
 */
internal data class CurrentMedicationUiState(
    val loadState: LoadState = LoadState.Loading,
    val presence: PresenceAnswer? = null,
    val savedPresence: PresenceAnswer? = null,
    val bundles: List<MedicationBundle> = emptyList(),
    val hadBundles: Boolean = false,
    val today: LocalDate? = null,
    val bundleName: String = "",
    val isClearDialogOpen: Boolean = false,
    val isLeaveDialogOpen: Boolean = false,
    val isResumeDialogOpen: Boolean = false,
    val isSaving: Boolean = false,
) {
    /** 든 약이 모두 끝난 약봉투의 id, 카드에 "끝난 약"을 표시 */
    val endedBundleIds: Set<String>
        get() =
            today
                ?.let { medicationList(bundles, it).ended }
                .orEmpty()
                .map { it.id }
                .toSet()

    /** 묶음 이름을 적어야 사진 등록과 [직접 등록]을 누를 수 있음 */
    val canRegister: Boolean
        get() = bundleName.isNotBlank()

    /**
     * 나갈 때 확인 팝업을 띄울지, 열 때의 답에서 바뀌었거나 [있어요]인데 적어 둔 이름이 있거나 이 화면에서 약을 모두 지웠을 때
     * 약봉투는 04-05에서 바로 저장되지만 [있어요]만 남으면 답과 약이 맞지 않아 물음
     */
    val hasChanges: Boolean
        get() {
            val isEveryBundleDeleted = hadBundles && bundles.isEmpty()
            return presence != savedPresence || (presence == PresenceAnswer.YES && (isEveryBundleDeleted || bundleName.isNotBlank()))
        }

    /** 확인 팝업이 하나라도 열려 있는지, 버튼을 거의 동시에 눌러도 팝업이 뜬 채 저장되지 않게 하는 데 씀 */
    val isAnyDialogOpen: Boolean
        get() = isLeaveDialogOpen || isClearDialogOpen || isResumeDialogOpen

    /** [있어요]는 등록한 묶음이 하나 이상일 때만, [없어요]는 바로 [다음으로]를 누를 수 있음 */
    val canGoNext: Boolean
        get() =
            loadState == LoadState.Loaded &&
                !isSaving &&
                when (presence) {
                    PresenceAnswer.YES -> bundles.isNotEmpty()
                    PresenceAnswer.NO -> true
                    else -> false
                }

    /** [있어요]인데 등록한 약이 없을 때 [다음으로] 위에 계속 보여 줄 이유 한 줄 */
    val blockedReason: String?
        get() = if (presence == PresenceAnswer.YES && bundles.isEmpty()) MEDICATION_REQUIRED_REASON else null
}

/** 01-12에서 화면 밖으로 알리는 일 */
internal sealed interface CurrentMedicationEvent {
    /** [다음으로]로 저장, 처음이면 01-13 · 수정이면 01-04로 이동 */
    data object Saved : CurrentMedicationEvent

    /** 건너뜀으로 저장, 01-04로 이동 */
    data object Skipped : CurrentMedicationEvent

    data object SaveFailed : CurrentMedicationEvent
}

// 임시 - 화면정의서에 문구 없음, 문구 확정되면 교체
private const val MEDICATION_REQUIRED_REASON = "약봉투를 하나 이상 등록하거나 [없어요]를 골라 주세요"
