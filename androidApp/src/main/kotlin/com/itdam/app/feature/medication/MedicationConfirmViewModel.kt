package com.itdam.app.feature.medication

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.isNotFound
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.today
import com.itdam.app.domain.model.InputDraftKey
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationBundleDraft
import com.itdam.app.domain.model.MedicationBundleInput
import com.itdam.app.domain.repository.MedicationBundleRepository
import com.itdam.app.domain.rule.MedicationBundleRegistrar
import com.itdam.app.domain.rule.MedicationDraft
import com.itdam.app.domain.rule.MedicationLimits
import com.itdam.app.domain.rule.asksMedicationNotification
import com.itdam.app.domain.rule.limitedInput
import com.itdam.app.domain.rule.toDraft
import com.itdam.app.domain.rule.toInput
import com.itdam.app.feature.draft.InputDraftSaver
import com.itdam.app.feature.questionnaire.LoadState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/**
 * 04-05 약봉투 내용이 맞나요?, 약을 하나씩 넣거나 고쳐 [저장하기]에서 묶음 전체를 한 번에 저장
 * [editingBundleId]가 있으면 저장된 약봉투를 불러와 고치는 상태, 없으면 04-04에서 적은 [bundleName]으로 새로 등록
 * [envelope]이 있으면 사진에서 읽은 약이 채워진 채로 시작
 * 새로 등록할 때 저장하기 전에 적던 내용은 기기에 남겨 두고, [resumesDraft]거나 같은 이름으로 다시 열면 이어서 채움
 */
internal class MedicationConfirmViewModel(
    bundleName: String?,
    private val editingBundleId: String?,
    envelope: CapturedEnvelope?,
    private val resumesDraft: Boolean,
    private val medicationBundleRepository: MedicationBundleRepository,
    private val inputDraftSaver: InputDraftSaver,
    timeProvider: TimeProvider,
) : ViewModel() {
    private val mutableUiState =
        MutableStateFlow(
            timeProvider.today().let { today ->
                MedicationConfirmUiState(
                    today = today,
                    form = MedicationBundleForm(name = bundleName.orEmpty(), startDate = today),
                    isEditing = editingBundleId != null,
                    loadState = if (editingBundleId == null) LoadState.Loaded else LoadState.Loading,
                )
            },
        )
    val uiState: StateFlow<MedicationConfirmUiState> = mutableUiState.asStateFlow()

    private val eventChannel = Channel<MedicationConfirmEvent>(Channel.BUFFERED)
    val events: Flow<MedicationConfirmEvent> = eventChannel.receiveAsFlow()

    // 저장에 실패한 뒤 다시 저장할 때 앞의 등록이 서버에 있는지 확인하도록 화면이 열려 있는 동안 유지
    // 적던 내용을 이어서 등록하면 앱이 꺼지기 전의 등록도 확인하도록 다시 만듦
    private var registrar = newRegistrar(unconfirmedInput = null)
    private var unconfirmedInput: MedicationBundleInput? = null

    // 다른 이름으로 등록하다 남은 내용을 아무것도 적지 않은 채 지우지 않도록, 이 화면에서 남긴 것이 있는지 봄
    private var hasKeptDraft = false

    init {
        if (envelope != null) applyEnvelope(envelope) else restoreDraft()
        load()
    }

    /**
     * 사진에서 읽은 약으로 목록을 채움, 다시 촬영해 읽기에 성공했을 때도 이 함수
     * 먹기 시작한 날은 조제일자(못 읽었으면 찍은 날)로 바꾸되 직접 고른 날은 그대로, 알림 답도 그대로 둠
     */
    fun applyEnvelope(envelope: CapturedEnvelope) {
        val medications = envelope.reading.medications.map { it.toDraft() }
        mutableUiState.update { state ->
            val startDate = if (state.isStartDatePicked) state.form.startDate else envelope.reading.dispensingDate ?: envelope.capturedOn
            state.copy(form = state.form.copy(startDate = startDate, medications = medications), readMedications = medications)
        }
        keepDraft()
    }

    /** 새로 등록하는 상태면 적던 내용으로 채움, 이어서 등록하러 왔는데 남은 것이 없으면 들어온 화면으로 돌아감 */
    private fun restoreDraft() {
        if (editingBundleId != null) return
        mutableUiState.update { it.copy(loadState = LoadState.Loading) }
        viewModelScope.launch {
            val draft = inputDraftSaver.getDraft(InputDraftKey.Medication) as? MedicationBundleDraft
            if (draft != null && (resumesDraft || draft.bundleName == mutableUiState.value.form.name)) {
                hasKeptDraft = true
                unconfirmedInput = draft.unconfirmedInput
                registrar = newRegistrar(draft.unconfirmedInput)
                mutableUiState.update { it.restoredWith(draft) }
            } else if (resumesDraft) {
                eventChannel.send(MedicationConfirmEvent.NothingToResume)
                return@launch
            }
            mutableUiState.update { it.copy(loadState = LoadState.Loaded) }
        }
    }

    /** [다시 촬영하기], 고친 것이 있으면 확인 팝업을 띄우고 참을 돌려주며 없으면 거짓, 저장 중에는 나가지 않음 */
    fun requestRetake(): Boolean {
        val state = mutableUiState.value
        if (state.isSaving) return true
        if (!state.hasMedicationChanges) return false
        mutableUiState.update { it.copy(isRetakeDialogOpen = true) }
        return true
    }

    /** 다시 촬영 확인 팝업을 닫음, 목록은 새로 읽기에 성공할 때까지 그대로 */
    fun dismissRetakeDialog() {
        mutableUiState.update { it.copy(isRetakeDialogOpen = false) }
    }

    /** 고치는 상태면 저장된 약봉투를 불러와 채움, 불러오기 실패 뒤 [다시 시도]도 이 함수, 이미 삭제된 약봉투면 안내 팝업 */
    fun load() {
        val bundleId = editingBundleId ?: return
        mutableUiState.update { it.copy(loadState = LoadState.Loading) }
        viewModelScope.launch {
            val result = medicationBundleRepository.getBundle(bundleId)
            when {
                result is ApiResult.Success -> {
                    val form = result.data.toForm()
                    mutableUiState.update { it.copy(loadState = LoadState.Loaded, form = form, initialForm = form) }
                }

                result.isNotFound -> {
                    mutableUiState.update { it.copy(isMissingDialogOpen = true) }
                }

                else -> {
                    mutableUiState.update { it.copy(loadState = LoadState.LoadFailed) }
                }
            }
        }
    }

    /** 고치는 상태의 묶음 이름 칸, 최대 글자 수를 넘는 글자는 받지 않음 */
    fun changeBundleName(name: String) {
        updateForm { it.copy(name = limitedInput(it.name, name, MedicationLimits.BUNDLE_NAME_MAX_LENGTH)) }
    }

    /** 먹기 시작한 날 칸을 눌러 달력을 엶 */
    fun openCalendar() {
        updateInput { it.copy(isCalendarOpen = true) }
    }

    /** 달력의 [닫기]나 바깥, 날짜는 그대로 */
    fun closeCalendar() {
        mutableUiState.update { it.copy(isCalendarOpen = false) }
    }

    /** 달력의 [선택 완료], 약마다 끝나는 날도 이 날부터 다시 셈 */
    fun selectStartDate(date: LocalDate) {
        updateInput { it.copy(form = it.form.copy(startDate = date), isStartDatePicked = true, isCalendarOpen = false) }
    }

    /** [받을게요] · [안 받을게요] */
    fun selectNotification(isEnabled: Boolean) {
        updateForm { it.copy(isNotificationEnabled = isEnabled) }
    }

    /** [약 추가하기], 빈 04-06 시트를 엶 */
    fun addMedication() {
        updateInput { it.copy(editing = EditingMedication(initial = MedicationDraft())) }
    }

    /** 약 줄의 연필, 그 약이 채워진 04-06 시트를 엶 */
    fun editMedication(index: Int) {
        updateInput { state ->
            val medication = state.form.medications.getOrNull(index) ?: return@updateInput state
            state.copy(editing = EditingMedication(initial = medication, index = index))
        }
    }

    /** 04-06 시트에 적은 값 */
    fun changeDraft(draft: MedicationDraft) {
        updateInput { it.copy(editing = it.editing?.copy(draft = draft)) }
    }

    /** 04-06의 [닫기]나 바깥, 적은 값을 버리고 목록은 그대로 */
    fun closeSheet() {
        mutableUiState.update { it.copy(editing = null, isDeleteDialogOpen = false) }
    }

    /** 04-06의 [약 등록하기]는 목록 맨 아래에 쌓고, [약 수정하기]는 그 자리의 약을 바꿈 */
    fun confirmMedication() {
        updateInput { state ->
            val editing = state.editing?.takeIf { it.draft.isComplete } ?: return@updateInput state
            // 시트에서 확인하고 눌렀으므로 읽지 못한 칸 표시를 지움
            val input = editing.draft.copy(needsCheck = emptySet())
            val medications =
                if (editing.index == null) {
                    state.form.medications + input
                } else {
                    state.form.medications.mapIndexed { index, medication -> if (index == editing.index) input else medication }
                }
            state.copy(form = state.form.copy(medications = medications), editing = null)
        }
    }

    /** 04-06의 [이 약 삭제], 확인 팝업을 띄움 */
    fun requestDeleteMedication() {
        updateInput { it.copy(isDeleteDialogOpen = true) }
    }

    /** 삭제 확인 팝업의 [취소]나 바깥, 시트로 돌아감 */
    fun dismissDeleteDialog() {
        mutableUiState.update { it.copy(isDeleteDialogOpen = false) }
    }

    /** 삭제 확인 팝업의 [삭제], 시트를 닫고 목록에서 뺌 */
    fun deleteMedication() {
        updateInput { state ->
            val index = state.editing?.index ?: return@updateInput state
            state.copy(
                form = state.form.copy(medications = state.form.medications.filterIndexed { position, _ -> position != index }),
                editing = null,
                isDeleteDialogOpen = false,
            )
        }
    }

    /**
     * [저장하기], 묶음 · 약 · 알림 여부를 한 번에 저장, 고치는 상태면 그 약봉투를 고쳐 저장
     * 확인 팝업이 열려 있으면 저장하지 않고, 이미 삭제된 약봉투면 안내 팝업
     */
    fun save() {
        val state = mutableUiState.value
        if (!state.canSave || state.isAnyDialogOpen) return
        val input =
            MedicationBundleInput(
                name = state.form.name.trim(),
                startDate = state.form.startDate,
                isNotificationEnabled = state.asksNotification && state.form.isNotificationEnabled == true,
                medications = state.form.inputs,
            )
        request {
            val result =
                if (editingBundleId == null) {
                    registrar.register(input)
                } else {
                    medicationBundleRepository.updateBundle(editingBundleId, input)
                }
            when {
                result is ApiResult.Success -> {
                    if (editingBundleId == null) inputDraftSaver.delete(InputDraftKey.Medication)
                    MedicationConfirmEvent.Saved(result.data)
                }

                editingBundleId != null && result.isNotFound -> {
                    mutableUiState.update { it.copy(isMissingDialogOpen = true) }
                    null
                }

                else -> {
                    MedicationConfirmEvent.SaveFailed
                }
            }
        }
    }

    /** 이미 삭제된 약봉투 안내 팝업의 [확인]이나 바깥, 고치던 내용을 버리고 들어온 화면에서 그 약봉투를 없앰 */
    fun confirmMissing() {
        val bundleId = editingBundleId ?: return
        mutableUiState.update { it.copy(isMissingDialogOpen = false) }
        viewModelScope.launch { eventChannel.send(MedicationConfirmEvent.Deleted(bundleId)) }
    }

    /** [약봉투 삭제], 확인 팝업을 띄움 */
    fun requestDeleteBundle() {
        updateInput { it.copy(isDeleteBundleDialogOpen = true) }
    }

    /** 약봉투 삭제 확인 팝업의 [취소]나 바깥 */
    fun dismissDeleteBundleDialog() {
        mutableUiState.update { it.copy(isDeleteBundleDialogOpen = false) }
    }

    /** 약봉투 삭제 확인 팝업의 [삭제], 묶음과 그 안의 약을 바로 삭제 */
    fun deleteBundle() {
        val bundleId = editingBundleId ?: return
        mutableUiState.update { it.copy(isDeleteBundleDialogOpen = false) }
        if (mutableUiState.value.isSaving) return
        request {
            when (medicationBundleRepository.deleteBundle(bundleId)) {
                is ApiResult.Success -> MedicationConfirmEvent.Deleted(bundleId)
                else -> MedicationConfirmEvent.SaveFailed
            }
        }
    }

    /** [뒤로], 저장하지 않은 입력이 있으면 확인 팝업을 띄우고 참을 돌려줌, 저장 중에는 나가지 않음 */
    fun requestLeave(): Boolean {
        val state = mutableUiState.value
        if (state.isSaving) return true
        if (!state.hasInput) return false
        mutableUiState.update { it.copy(isLeaveDialogOpen = true) }
        return true
    }

    /** 나가기 확인 팝업의 [나가기], 적던 내용을 버림 */
    fun confirmLeave() {
        dismissLeaveDialog()
        if (editingBundleId == null) inputDraftSaver.delete(InputDraftKey.Medication)
    }

    /** 나가기 확인 팝업의 [취소]나 바깥, 입력 유지 */
    fun dismissLeaveDialog() {
        mutableUiState.update { it.copy(isLeaveDialogOpen = false) }
    }

    // 성공하면 화면을 떠날 때까지 버튼을 꺼 두어 두 번 저장되지 않게 하고, 실패하거나 알릴 일 없이 끝나면 다시 누를 수 있게 켬
    private fun request(block: suspend () -> MedicationConfirmEvent?) {
        mutableUiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val event = block()
            if (event == null || event == MedicationConfirmEvent.SaveFailed) mutableUiState.update { it.copy(isSaving = false) }
            event?.let { eventChannel.send(it) }
        }
    }

    // 저장 중에 고친 값은 저장되지 않으므로, 저장이나 삭제가 끝날 때까지 입력을 받지 않음
    private fun updateInput(change: (MedicationConfirmUiState) -> MedicationConfirmUiState) {
        mutableUiState.update { state -> if (state.isSaving) state else change(state) }
        keepDraft()
    }

    private fun newRegistrar(unconfirmedInput: MedicationBundleInput?): MedicationBundleRegistrar =
        MedicationBundleRegistrar(medicationBundleRepository, unconfirmedInput, onUnconfirmedChange = ::keepUnconfirmed)

    /** 응답을 받기 전에 앱이 꺼져도 다음에 이어서 저장할 때 서버에 있는지 확인하도록 함께 남김 */
    private fun keepUnconfirmed(input: MedicationBundleInput?) {
        unconfirmedInput = input
        hasKeptDraft = true
        inputDraftSaver.save(mutableUiState.value.toDraft(input))
    }

    /** 새로 등록하는 내용을 기기에 남김, 저장된 약봉투를 고치는 중에는 남기지 않음 */
    private fun keepDraft() {
        val state = mutableUiState.value
        if (editingBundleId != null || state.isSaving) return
        if (state.hasInput) {
            hasKeptDraft = true
            inputDraftSaver.save(state.toDraft(unconfirmedInput))
        } else if (hasKeptDraft) {
            inputDraftSaver.delete(InputDraftKey.Medication)
        }
    }

    private fun updateForm(change: (MedicationBundleForm) -> MedicationBundleForm) {
        updateInput { it.copy(form = change(it.form)) }
    }
}

// 필요할 때 먹는 약만 든 묶음은 알림을 묻지 않았으므로 고르지 않은 것으로 채움
private fun MedicationBundle.toForm(): MedicationBundleForm {
    val drafts = medications.map { it.toInput().toDraft() }
    return MedicationBundleForm(
        name = name,
        startDate = startDate,
        isNotificationEnabled = isNotificationEnabled.takeIf { asksMedicationNotification(medications.map { it.toInput() }) },
        medications = drafts,
    )
}

/** 적던 내용으로 채움, 날짜를 직접 고르지 않았으면 오늘로 두고, 뒤로 갈 때 버릴 것이 있는지 견주도록 처음 값은 이름만 적은 상태로 둠 */
private fun MedicationConfirmUiState.restoredWith(draft: MedicationBundleDraft): MedicationConfirmUiState =
    copy(
        form =
            MedicationBundleForm(
                name = draft.bundleName,
                startDate = draft.startDate ?: today,
                isNotificationEnabled = draft.isNotificationEnabled,
                medications = draft.medications,
            ),
        initialForm = MedicationBundleForm(name = draft.bundleName, startDate = today),
        isStartDatePicked = draft.startDate != null,
        isDraftRestored = true,
    )

private fun MedicationConfirmUiState.toDraft(unconfirmedInput: MedicationBundleInput?): MedicationBundleDraft =
    MedicationBundleDraft(
        bundleName = form.name,
        startDate = form.startDate.takeIf { isStartDatePicked || isFromPhoto },
        isNotificationEnabled = form.isNotificationEnabled,
        medications = form.medications,
        unconfirmedInput = unconfirmedInput,
    )
