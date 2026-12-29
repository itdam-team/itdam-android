package com.itdam.app.feature.visit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.isNotFound
import com.itdam.app.core.result.isPastDate
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.today
import com.itdam.app.domain.model.VisitDisease
import com.itdam.app.domain.model.VisitSchedule
import com.itdam.app.domain.repository.VisitRepository
import com.itdam.app.domain.rule.VisitScheduleLimits
import com.itdam.app.domain.rule.VisitScheduleRegistrar
import com.itdam.app.domain.rule.isSelectableVisitDate
import com.itdam.app.domain.rule.limitedInput
import com.itdam.app.feature.draft.InputDraftSaver
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * 03-02 진료 일정 입력, 병원 또는 진료과 · 방문일 · 방문 시간 · 병 · 준비할 것 입력과 [일정 저장] 처리
 * [editingVisitId]가 있으면 수정 상태로 저장된 값을 채워 열고 [일정 삭제]도 처리
 */
internal class VisitScheduleInputViewModel(
    private val editingVisitId: String?,
    private val visitRepository: VisitRepository,
    private val timeProvider: TimeProvider,
    private val inputDraftSaver: InputDraftSaver,
) : ViewModel() {
    private val mutableUiState =
        MutableStateFlow(
            VisitScheduleInputUiState(
                today = timeProvider.today(),
                isEditing = editingVisitId != null,
                isLoading = editingVisitId != null,
            ),
        )
    val uiState: StateFlow<VisitScheduleInputUiState> = mutableUiState.asStateFlow()

    private val eventChannel = Channel<VisitScheduleInputEvent>(Channel.BUFFERED)
    val events: Flow<VisitScheduleInputEvent> = eventChannel.receiveAsFlow()

    private val registrar = VisitScheduleRegistrar(visitRepository)

    init {
        load()
    }

    /** 수정 상태면 저장된 일정을 불러와 칸을 채움, 불러오기 실패 뒤 [다시 시도]도 이 함수 */
    fun load() {
        val visitId = editingVisitId ?: return
        mutableUiState.update { it.copy(isLoading = true, isLoadFailed = false) }
        viewModelScope.launch {
            val result = visitRepository.getVisitSchedule(visitId)
            if (result.isNotFound) inputDraftSaver.deleteVisit(visitId)
            mutableUiState.update {
                when {
                    result is ApiResult.Success -> it.filledWith(result.data)
                    result.isNotFound -> it.copy(isMissingDialogOpen = true)
                    else -> it.copy(isLoading = false, isLoadFailed = true)
                }
            }
        }
    }

    /** 병원 또는 진료과 칸 입력, 최대 글자 수를 넘는 글자는 받지 않음 */
    fun changeHospitalText(text: String) {
        updateInput { it.copy(hospitalText = limitedInput(it.hospitalText, text, VisitScheduleLimits.HOSPITAL_TEXT_MAX_LENGTH)) }
    }

    /** 방문일 칸을 눌러 달력을 엶 */
    fun openCalendar() {
        updateInput { it.copy(isCalendarOpen = true) }
    }

    /** [닫기]나 바깥을 눌러 달력을 닫음, 방문일은 그대로 */
    fun closeCalendar() {
        mutableUiState.update { it.copy(isCalendarOpen = false) }
    }

    /** 달력의 [선택 완료], 오늘보다 과거 날짜는 넣지 않음 */
    fun selectDate(date: LocalDate) {
        updateInput { state ->
            if (isSelectableVisitDate(date, state.today)) state.copy(date = date, isCalendarOpen = false) else state
        }
    }

    /** 방문 시간 칸을 눌러 시간 칩을 펼치거나 접음 */
    fun toggleTimeChips() {
        updateInput { it.copy(isTimeChipsOpen = !it.isTimeChipsOpen) }
    }

    /** 시간 칩을 고르면 칩을 접음, 고른 칩을 다시 누르면 시각을 비움 */
    fun selectTime(time: LocalTime) {
        updateInput { state ->
            state.copy(time = if (state.time == time) null else time, isTimeChipsOpen = false)
        }
    }

    /** 병 칩, 고른 칩을 다시 누르면 풀림 */
    fun toggleDisease(disease: VisitDisease) {
        updateInput { it.copy(disease = if (it.disease == disease) null else disease) }
    }

    /** 그 밖의 진료일 때 병명 칸 입력, 최대 글자 수를 넘는 글자는 받지 않음 */
    fun changeCustomDiseaseName(name: String) {
        updateInput {
            it.copy(customDiseaseName = limitedInput(it.customDiseaseName, name, VisitScheduleLimits.CUSTOM_DISEASE_NAME_MAX_LENGTH))
        }
    }

    /** 준비할 것 칸을 눌러 시트를 엶 */
    fun openPrepNoteSheet() {
        updateInput { it.copy(isPrepNoteSheetOpen = true) }
    }

    /** [닫기]나 바깥을 눌러 시트를 닫음, 준비할 것은 그대로 */
    fun closePrepNoteSheet() {
        mutableUiState.update { it.copy(isPrepNoteSheetOpen = false) }
    }

    /** 시트의 [추가하기], 적은 글을 준비할 것 칸에 넣고 시트를 닫음, 최대 글자 수를 넘는 글자는 받지 않음 */
    fun applyPrepNote(note: String) {
        updateInput {
            it.copy(prepNote = note.take(VisitScheduleLimits.PREP_NOTE_MAX_LENGTH), isPrepNoteSheetOpen = false)
        }
    }

    /**
     * [뒤로], 저장하지 않은 입력이 있으면 나가기 확인 팝업을 띄우고 참을 돌려주며 없으면 거짓
     * 저장 · 삭제 중에 나가면 처리가 취소될 수 있어, 팝업 없이 참을 돌려주고 화면에 머묾
     */
    fun requestLeave(): Boolean {
        val state = mutableUiState.value
        if (state.isSaving) return true
        if (!state.hasUnsavedChanges) return false
        mutableUiState.update { it.copy(isLeaveDialogOpen = true) }
        return true
    }

    /** 나가기 확인 팝업의 [취소]나 바깥, 팝업만 닫고 입력 유지 */
    fun dismissLeaveDialog() {
        mutableUiState.update { it.copy(isLeaveDialogOpen = false) }
    }

    /** [일정 삭제], 삭제 확인 팝업을 띄움 */
    fun requestDelete() {
        updateInput { it.copy(isDeleteDialogOpen = true) }
    }

    /** 삭제 확인 팝업의 [취소]나 바깥, 팝업만 닫음 */
    fun dismissDeleteDialog() {
        mutableUiState.update { it.copy(isDeleteDialogOpen = false) }
    }

    /** 삭제 확인 팝업의 [삭제], 일정을 지움 */
    fun delete() {
        val visitId = editingVisitId ?: return
        dismissDeleteDialog()
        if (mutableUiState.value.isSaving) return
        mutableUiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val event =
                when (visitRepository.deleteVisitSchedule(visitId)) {
                    is ApiResult.Success -> VisitScheduleInputEvent.Deleted
                    else -> VisitScheduleInputEvent.SaveFailed
                }
            // 지운 진료에서 적던 메모와 요약은 다시 열 곳이 없음
            if (event == VisitScheduleInputEvent.Deleted) inputDraftSaver.deleteVisit(visitId)
            finishSaving(event)
        }
    }

    /**
     * [일정 저장], 병원 또는 진료과와 방문일을 채웠을 때만 저장, 수정 상태면 고친 값으로 바꿈
     * 확인 팝업이 열려 있으면 저장하지 않음
     */
    fun save() {
        val state = mutableUiState.value
        if (!state.canSave || state.isAnyDialogOpen) return
        val schedule = state.toSchedule() ?: return
        mutableUiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val event =
                if (editingVisitId == null) {
                    val result = registrar.register(schedule)
                    when {
                        result is ApiResult.Success -> {
                            VisitScheduleInputEvent.Created(result.data, isToday = schedule.date == timeProvider.today())
                        }

                        result.isPastDate -> {
                            VisitScheduleInputEvent.DatePassed
                        }

                        else -> {
                            VisitScheduleInputEvent.SaveFailed
                        }
                    }
                } else {
                    val result = visitRepository.updateVisitSchedule(editingVisitId, schedule)
                    if (result.isNotFound) {
                        inputDraftSaver.deleteVisit(editingVisitId)
                        mutableUiState.update { it.copy(isMissingDialogOpen = true) }
                        return@launch
                    }
                    when {
                        result is ApiResult.Success -> VisitScheduleInputEvent.Updated
                        result.isPastDate -> VisitScheduleInputEvent.DatePassed
                        else -> VisitScheduleInputEvent.SaveFailed
                    }
                }
            finishSaving(event)
        }
    }

    /** 이미 삭제된 진료 안내 팝업을 닫음, 이어서 들어온 화면으로 돌아감 */
    fun dismissMissingDialog() {
        mutableUiState.update { it.copy(isMissingDialogOpen = false) }
    }

    // 저장 중에 고친 값은 저장되지 않으므로, 저장이나 삭제가 끝날 때까지 입력을 받지 않음
    private fun updateInput(change: (VisitScheduleInputUiState) -> VisitScheduleInputUiState) {
        mutableUiState.update { state -> if (state.isSaving) state else change(state) }
    }

    // 성공하면 화면을 떠날 때까지 저장 중으로 두어 같은 일정이 두 번 저장되지 않게 하고, 실패하면 다시 누를 수 있게 켬
    private suspend fun finishSaving(event: VisitScheduleInputEvent) {
        if (event == VisitScheduleInputEvent.SaveFailed) mutableUiState.update { it.copy(isSaving = false) }
        if (event == VisitScheduleInputEvent.DatePassed) {
            // 자정을 넘겨 지난 날짜가 된 것이라, 달력의 오늘도 새로 맞춤
            mutableUiState.update { it.copy(isSaving = false, date = null, today = timeProvider.today()) }
        }
        eventChannel.send(event)
    }
}

private fun VisitScheduleInputUiState.filledWith(schedule: VisitSchedule): VisitScheduleInputUiState =
    copy(
        hospitalText = schedule.hospitalText,
        date = schedule.date,
        time = schedule.time,
        disease = schedule.disease,
        customDiseaseName = schedule.customDiseaseName.orEmpty(),
        prepNote = schedule.prepNote.orEmpty(),
        savedSchedule = schedule,
        isLoading = false,
        isLoadFailed = false,
    )
