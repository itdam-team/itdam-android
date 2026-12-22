package com.itdam.app.feature.medication

import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationInput
import com.itdam.app.domain.rule.MedicationBundleSaveBlock
import com.itdam.app.domain.rule.MedicationDraft
import com.itdam.app.domain.rule.asksMedicationNotification
import com.itdam.app.domain.rule.medicationBundleSaveBlock
import kotlinx.datetime.LocalDate

/** 04-05 약봉투 내용이 맞나요? 화면 상태, 먹기 시작한 날 · 알림 여부 · 넣은 약 목록 */
internal data class MedicationConfirmUiState(
    val today: LocalDate,
    val startDate: LocalDate = today,
    val isNotificationEnabled: Boolean? = null,
    val medications: List<MedicationInput> = emptyList(),
    val editing: EditingMedication? = null,
    val isDeleteDialogOpen: Boolean = false,
    val isCalendarOpen: Boolean = false,
    val isLeaveDialogOpen: Boolean = false,
    val isSaving: Boolean = false,
) {
    /** 복약 알림 질문을 보일지, 필요할 때 먹는 약만 있으면 숨김 */
    val asksNotification: Boolean
        get() = asksMedicationNotification(medications)

    /** [저장하기]를 누를 수 없는 이유, 버튼 위에 한 줄로 보여 줌 */
    val saveBlock: MedicationBundleSaveBlock?
        get() = medicationBundleSaveBlock(medications, isNotificationEnabled)

    /** [저장하기]를 누를 수 있는지 */
    val canSave: Boolean
        get() = saveBlock == null && !isSaving

    /** 저장하지 않은 입력이 있는지, 있으면 뒤로 갈 때 확인 팝업을 띄움 */
    val hasInput: Boolean
        get() = medications.isNotEmpty() || isNotificationEnabled != null || startDate != today
}

/**
 * 04-06 시트에서 적는 중인 약
 *
 * @param initial 시트를 열 때의 값, 적거나 고친 것이 있는지 견줌
 * @param index 목록에서 고치는 약의 자리, 새로 넣는 약이면 null
 */
internal data class EditingMedication(
    val initial: MedicationDraft,
    val draft: MedicationDraft = initial,
    val index: Int? = null,
) {
    /** 적거나 고친 것이 있는지, 있으면 시트를 닫기 전에 확인 */
    val hasChanges: Boolean
        get() = draft != initial

    /** [약 추가하기]로 연 새 약인지 */
    val isNew: Boolean
        get() = index == null
}

/** 04-05에서 화면 밖으로 알리는 일 */
internal sealed interface MedicationConfirmEvent {
    /** 묶음을 저장함, 04-04로 돌아가 약봉투 카드로 쌓임 */
    data class Saved(
        val bundle: MedicationBundle,
    ) : MedicationConfirmEvent

    /** 저장하지 못함, 화면과 입력은 그대로 두고 「저장하지 못했어요」 토스트 */
    data object SaveFailed : MedicationConfirmEvent
}
