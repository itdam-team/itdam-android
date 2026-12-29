package com.itdam.app.feature.medication

import com.itdam.app.domain.model.EnvelopeReading
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationInput
import com.itdam.app.domain.rule.MedicationBundleSaveBlock
import com.itdam.app.domain.rule.MedicationDraft
import com.itdam.app.domain.rule.asksMedicationNotification
import com.itdam.app.domain.rule.medicationBundleSaveBlock
import com.itdam.app.feature.questionnaire.LoadState
import kotlinx.datetime.LocalDate

/**
 * 04-05 약봉투 내용이 맞나요? 화면 상태
 *
 * @param form 지금 화면에 적힌 값
 * @param initialForm 화면을 열 때의 값, 저장하지 않은 입력이 있는지 견줌
 * @param isEditing 저장된 약봉투를 고치는 상태인지, 묶음 이름 칸과 [약봉투 삭제]를 보임
 * @param readMedications 약봉투 사진에서 읽은 그대로의 약, 사진으로 들어오지 않았으면 null
 * @param isDraftRestored 저장하기 전에 적던 내용으로 채웠는지, 안내 한 줄을 보임
 * @param isStartDatePicked 먹기 시작한 날을 직접 골랐는지, 골랐으면 다시 촬영해도 그대로 둠
 */
internal data class MedicationConfirmUiState(
    val today: LocalDate,
    val form: MedicationBundleForm,
    val initialForm: MedicationBundleForm = form,
    val isEditing: Boolean = false,
    val readMedications: List<MedicationDraft>? = null,
    val isStartDatePicked: Boolean = false,
    val isDraftRestored: Boolean = false,
    val loadState: LoadState = LoadState.Loaded,
    val editing: EditingMedication? = null,
    val isDeleteDialogOpen: Boolean = false,
    val isDeleteBundleDialogOpen: Boolean = false,
    val isCalendarOpen: Boolean = false,
    val isLeaveDialogOpen: Boolean = false,
    val isRetakeDialogOpen: Boolean = false,
    val isMissingDialogOpen: Boolean = false,
    val isSaving: Boolean = false,
) {
    /** 약봉투 사진으로 들어온 상태인지, [다시 촬영하기]를 보임 */
    val isFromPhoto: Boolean
        get() = readMedications != null

    /** 읽은 약을 고치거나 더하고 뺐는지, 다시 촬영하기 전에 확인 */
    val hasMedicationChanges: Boolean
        get() = readMedications != null && form.medications != readMedications

    /** 복약 알림 질문을 보일지, 필요할 때 먹는 약만 있으면 숨김 */
    val asksNotification: Boolean
        get() = asksMedicationNotification(form.inputs)

    /** [저장하기]를 누를 수 없는 이유, 버튼 위에 한 줄로 보여 줌 */
    val saveBlock: MedicationBundleSaveBlock?
        get() =
            medicationBundleSaveBlock(
                bundleName = form.name,
                medications = form.inputs,
                isNotificationEnabled = form.isNotificationEnabled,
                hasUnchecked = form.medications.any { it.needsCheck.isNotEmpty() },
            )

    /** 확인 팝업이 하나라도 열려 있는지, 버튼을 거의 동시에 눌러도 팝업이 뜬 채 저장되지 않게 하는 데 씀 */
    val isAnyDialogOpen: Boolean
        get() = isLeaveDialogOpen || isDeleteDialogOpen || isDeleteBundleDialogOpen || isRetakeDialogOpen || isMissingDialogOpen

    /** [저장하기]를 누를 수 있는지 */
    val canSave: Boolean
        get() = loadState == LoadState.Loaded && saveBlock == null && !isSaving

    /** 저장하지 않은 입력이 있는지, 있으면 뒤로 갈 때 확인 팝업을 띄움 */
    val hasInput: Boolean
        get() = form != initialForm
}

/**
 * 04-05에 적힌 약봉투 하나
 *
 * @param isNotificationEnabled 알림을 받을지, 아직 고르지 않았으면 null
 */
internal data class MedicationBundleForm(
    val name: String,
    val startDate: LocalDate,
    val isNotificationEnabled: Boolean? = null,
    val medications: List<MedicationDraft> = emptyList(),
) {
    /** 저장할 약 목록 */
    val inputs: List<MedicationInput>
        get() = medications.map { it.toInput() }
}

/**
 * 사진에서 읽은 약봉투
 *
 * @param capturedOn 찍거나 고른 날, 조제일자를 읽지 못했을 때 먹기 시작한 날로 씀
 */
internal data class CapturedEnvelope(
    val reading: EnvelopeReading,
    val capturedOn: LocalDate,
)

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
    /** 새 약봉투를 등록하거나 고친 약봉투를 저장함, 들어온 화면으로 돌아감 */
    data class Saved(
        val bundle: MedicationBundle,
    ) : MedicationConfirmEvent

    /** 약봉투를 삭제했거나 이미 삭제된 약봉투임, 들어온 화면으로 돌아감 */
    data class Deleted(
        val bundleId: String,
    ) : MedicationConfirmEvent

    /** 이어서 등록하러 왔는데 적던 내용이 이미 없음, 들어온 화면으로 돌아감 */
    data object NothingToResume : MedicationConfirmEvent

    /** 저장이나 삭제를 하지 못함, 화면과 입력은 그대로 두고 「저장하지 못했어요」 토스트 */
    data object SaveFailed : MedicationConfirmEvent
}
