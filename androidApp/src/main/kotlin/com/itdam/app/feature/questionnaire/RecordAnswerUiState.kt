package com.itdam.app.feature.questionnaire

import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.model.RecordPeriod

/**
 * 01-07 ~ 01-10 기록 하나의 입력 값, 화면마다 칸의 뜻이 다름
 * [primary]는 꼭 적어야 하는 칸(증상 · 수술 이름 · 입원 이유 · 의료기구 종류), [secondary]는 비워 둘 수 있는 칸(약 이름 · 입원 병원 · 비고)
 * [id]는 저장된 기록을 고칠 때 새 기록으로 바뀌지 않게 하는 값, 새로 적은 기록이면 null
 */
internal data class RecordDraft(
    val primary: String = "",
    val secondary: String = "",
    val period: RecordPeriod? = null,
    val id: String? = null,
) {
    /** 꼭 적어야 하는 칸을 채웠는지, [기록 추가]와 [수정 완료]를 켤지 정함 */
    val isFilled: Boolean
        get() = primary.isNotBlank()

    /** 앞뒤 빈칸을 지운 값, 기록 카드로 접을 때 씀 */
    fun trimmed(): RecordDraft = copy(primary = primary.trim(), secondary = secondary.trim())
}

/** 연도 고르기 시트가 어느 칸의 연도를 고르는지, 아래 새 기록 칸 또는 펼친 카드 */
internal enum class PeriodTarget { NEW, EDITING }

/** 01-07 ~ 01-10 있나요 답과 기록 카드 목록을 적는 화면 상태 */
internal data class RecordAnswerUiState(
    val loadState: LoadState = LoadState.Loading,
    val presence: PresenceAnswer? = null,
    val records: List<RecordDraft> = emptyList(),
    val savedPresence: PresenceAnswer? = null,
    val savedRecords: List<RecordDraft> = emptyList(),
    val newDraft: RecordDraft = RecordDraft(),
    val editingIndex: Int? = null,
    val editingDraft: RecordDraft = RecordDraft(),
    val deletingIndex: Int? = null,
    val periodTarget: PeriodTarget? = null,
    val years: List<Int> = emptyList(),
    val isLeaveDialogOpen: Boolean = false,
    val isSaving: Boolean = false,
) {
    /** 들어올 때의 답에서 바뀐 것, 추가하지 않은 입력, 펼친 카드에서 고친 값이 있는지, 뒤로 갈 때 나가기 확인 팝업을 띄울지 정함 */
    val hasChanges: Boolean
        get() {
            val isEditChanged = editingIndex != null && editingDraft != records.getOrNull(editingIndex)
            return presence != savedPresence || records != savedRecords || newDraft != RecordDraft() || isEditChanged
        }

    /** 확인 팝업이 하나라도 열려 있는지, 버튼을 거의 동시에 눌러도 팝업이 뜬 채 저장되지 않게 하는 데 씀 */
    val isAnyDialogOpen: Boolean
        get() = isLeaveDialogOpen || deletingIndex != null

    /** [있어요]면 기록이 하나 이상 있어야 하고, [없어요]면 바로 [다음으로]를 누를 수 있음 */
    val canGoNext: Boolean
        get() =
            loadState == LoadState.Loaded &&
                !isSaving &&
                when (presence) {
                    PresenceAnswer.YES -> records.isNotEmpty()
                    PresenceAnswer.NO -> true
                    else -> false
                }

    /** [있어요]인데 기록이 없을 때 [다음으로] 위에 계속 보여 줄 이유 한 줄 */
    val blockedReason: String?
        get() = if (presence == PresenceAnswer.YES && records.isEmpty()) RECORD_REQUIRED_REASON else null

    /** 펼친 카드가 없을 때만 다른 카드의 [수정하기]를 켬 */
    val canStartEdit: Boolean
        get() = editingIndex == null

    /** 연도 고르기 시트에 먼저 골라 둘 값 */
    val pickingPeriod: RecordPeriod?
        get() =
            when (periodTarget) {
                PeriodTarget.NEW -> newDraft.period
                PeriodTarget.EDITING -> editingDraft.period
                null -> null
            }
}

/** 01-07 ~ 01-10에서 화면 밖으로 알리는 일 */
internal sealed interface RecordAnswerEvent {
    /** [다음으로]로 저장, 화면마다 다음 화면으로 이동 */
    data object Saved : RecordAnswerEvent

    /** 건너뜀으로 저장, [nextItem]이 없으면 01-04로 이동 */
    data class Skipped(
        val nextItem: QuestionnaireItem?,
    ) : RecordAnswerEvent

    data object SaveFailed : RecordAnswerEvent
}

// 임시 - 화면정의서에 문구 없음, 문구 확정되면 교체
private const val RECORD_REQUIRED_REASON = "기록을 하나 이상 추가하거나 [없어요]를 골라 주세요"
