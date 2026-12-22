package com.itdam.app.feature.medication

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.today
import com.itdam.app.domain.model.MedicationBundleInput
import com.itdam.app.domain.repository.MedicationBundleRepository
import com.itdam.app.domain.rule.MedicationDraft
import com.itdam.app.domain.rule.toDraft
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
 * 04-05 약봉투 내용이 맞나요?, 약을 하나씩 넣어 목록을 만들고 [저장하기]에서 묶음 전체를 한 번에 저장
 * [bundleName]은 04-04에서 적은 묶음 이름
 */
internal class MedicationConfirmViewModel(
    private val bundleName: String,
    private val medicationBundleRepository: MedicationBundleRepository,
    timeProvider: TimeProvider,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(MedicationConfirmUiState(today = timeProvider.today()))
    val uiState: StateFlow<MedicationConfirmUiState> = mutableUiState.asStateFlow()

    private val eventChannel = Channel<MedicationConfirmEvent>(Channel.BUFFERED)
    val events: Flow<MedicationConfirmEvent> = eventChannel.receiveAsFlow()

    /** 먹기 시작한 날 칸을 눌러 달력을 엶 */
    fun openCalendar() {
        mutableUiState.update { it.copy(isCalendarOpen = true) }
    }

    /** 달력의 [닫기]나 바깥, 날짜는 그대로 */
    fun closeCalendar() {
        mutableUiState.update { it.copy(isCalendarOpen = false) }
    }

    /** 달력의 [선택 완료], 약마다 끝나는 날도 이 날부터 다시 셈 */
    fun selectStartDate(date: LocalDate) {
        mutableUiState.update { it.copy(startDate = date, isCalendarOpen = false) }
    }

    /** [받을게요] · [안 받을게요] */
    fun selectNotification(isEnabled: Boolean) {
        mutableUiState.update { it.copy(isNotificationEnabled = isEnabled) }
    }

    /** [약 추가하기], 빈 04-06 시트를 엶 */
    fun addMedication() {
        mutableUiState.update { it.copy(editing = EditingMedication(initial = MedicationDraft())) }
    }

    /** 약 줄의 연필, 그 약이 채워진 04-06 시트를 엶 */
    fun editMedication(index: Int) {
        mutableUiState.update { state ->
            val medication = state.medications.getOrNull(index) ?: return@update state
            state.copy(editing = EditingMedication(initial = medication.toDraft(), index = index))
        }
    }

    /** 04-06 시트에 적은 값 */
    fun changeDraft(draft: MedicationDraft) {
        mutableUiState.update { it.copy(editing = it.editing?.copy(draft = draft)) }
    }

    /** 04-06의 [닫기]나 바깥, 적은 값을 버리고 목록은 그대로 */
    fun closeSheet() {
        mutableUiState.update { it.copy(editing = null, isDeleteDialogOpen = false) }
    }

    /** 04-06의 [약 등록하기]는 목록 맨 아래에 쌓고, [약 수정하기]는 그 자리의 약을 바꿈 */
    fun confirmMedication() {
        mutableUiState.update { state ->
            val editing = state.editing?.takeIf { it.draft.isComplete } ?: return@update state
            val input = editing.draft.toInput()
            val medications =
                if (editing.index == null) {
                    state.medications + input
                } else {
                    state.medications.mapIndexed { index, medication -> if (index == editing.index) input else medication }
                }
            state.copy(medications = medications, editing = null)
        }
    }

    /** 04-06의 [이 약 삭제], 확인 팝업을 띄움 */
    fun requestDeleteMedication() {
        mutableUiState.update { it.copy(isDeleteDialogOpen = true) }
    }

    /** 삭제 확인 팝업의 [취소]나 바깥, 시트로 돌아감 */
    fun dismissDeleteDialog() {
        mutableUiState.update { it.copy(isDeleteDialogOpen = false) }
    }

    /** 삭제 확인 팝업의 [삭제], 시트를 닫고 목록에서 뺌 */
    fun deleteMedication() {
        mutableUiState.update { state ->
            val index = state.editing?.index ?: return@update state
            state.copy(
                medications = state.medications.filterIndexed { position, _ -> position != index },
                editing = null,
                isDeleteDialogOpen = false,
            )
        }
    }

    /** [저장하기], 묶음 · 약 · 알림 여부를 한 번에 저장 */
    fun save() {
        val state = mutableUiState.value
        if (!state.canSave) return
        mutableUiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result =
                medicationBundleRepository.createBundle(
                    MedicationBundleInput(
                        name = bundleName,
                        startDate = state.startDate,
                        isNotificationEnabled = state.asksNotification && state.isNotificationEnabled == true,
                        medications = state.medications,
                    ),
                )
            val event =
                when (result) {
                    is ApiResult.Success -> MedicationConfirmEvent.Saved(result.data)
                    else -> MedicationConfirmEvent.SaveFailed
                }
            // 저장에 성공하면 화면을 떠날 때까지 버튼을 꺼 두어 두 번 저장되지 않게 함
            if (event == MedicationConfirmEvent.SaveFailed) mutableUiState.update { it.copy(isSaving = false) }
            eventChannel.send(event)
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

    /** 나가기 확인 팝업의 [취소]나 바깥, 입력 유지 */
    fun dismissLeaveDialog() {
        mutableUiState.update { it.copy(isLeaveDialogOpen = false) }
    }
}
