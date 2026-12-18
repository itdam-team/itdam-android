package com.itdam.app.feature.visit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.today
import com.itdam.app.domain.model.VisitDisease
import com.itdam.app.domain.model.VisitSchedule
import com.itdam.app.domain.repository.VisitRepository
import com.itdam.app.domain.rule.VisitScheduleLimits
import com.itdam.app.domain.rule.isSelectableVisitDate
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

/** 03-02 진료 일정 입력, 병원 또는 진료과 · 방문일 · 방문 시간 · 병 · 준비할 것 입력과 [일정 저장] 처리 */
internal class VisitScheduleInputViewModel(
    private val visitRepository: VisitRepository,
    timeProvider: TimeProvider,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(VisitScheduleInputUiState(today = timeProvider.today()))
    val uiState: StateFlow<VisitScheduleInputUiState> = mutableUiState.asStateFlow()

    private val eventChannel = Channel<VisitScheduleInputEvent>(Channel.BUFFERED)
    val events: Flow<VisitScheduleInputEvent> = eventChannel.receiveAsFlow()

    /** 병원 또는 진료과 칸 입력, 최대 글자 수를 넘는 글자는 받지 않음 */
    fun changeHospitalText(text: String) {
        mutableUiState.update { it.copy(hospitalText = text.take(VisitScheduleLimits.HOSPITAL_TEXT_MAX_LENGTH)) }
    }

    /** 방문일 칸을 눌러 달력을 엶 */
    fun openCalendar() {
        mutableUiState.update { it.copy(isCalendarOpen = true) }
    }

    /** [닫기]나 바깥을 눌러 달력을 닫음, 방문일은 그대로 */
    fun closeCalendar() {
        mutableUiState.update { it.copy(isCalendarOpen = false) }
    }

    /** 달력의 [선택 완료], 오늘보다 과거 날짜는 넣지 않음 */
    fun selectDate(date: LocalDate) {
        mutableUiState.update { state ->
            if (isSelectableVisitDate(date, state.today)) state.copy(date = date, isCalendarOpen = false) else state
        }
    }

    /** 방문 시간 칸을 눌러 시간 칩을 펼치거나 접음 */
    fun toggleTimeChips() {
        mutableUiState.update { it.copy(isTimeChipsOpen = !it.isTimeChipsOpen) }
    }

    /** 시간 칩을 고르면 칩을 접음, 고른 칩을 다시 누르면 시각을 비움 */
    fun selectTime(time: LocalTime) {
        mutableUiState.update { state ->
            state.copy(time = if (state.time == time) null else time, isTimeChipsOpen = false)
        }
    }

    /** 병 칩, 고른 칩을 다시 누르면 풀림 */
    fun toggleDisease(disease: VisitDisease) {
        mutableUiState.update { it.copy(disease = if (it.disease == disease) null else disease) }
    }

    /** 그 밖의 진료일 때 병명 칸 입력, 최대 글자 수를 넘는 글자는 받지 않음 */
    fun changeCustomDiseaseName(name: String) {
        mutableUiState.update {
            it.copy(customDiseaseName = name.take(VisitScheduleLimits.CUSTOM_DISEASE_NAME_MAX_LENGTH))
        }
    }

    /** 준비할 것 칸을 눌러 시트를 엶 */
    fun openPrepNoteSheet() {
        mutableUiState.update { it.copy(isPrepNoteSheetOpen = true) }
    }

    /** [닫기]나 바깥을 눌러 시트를 닫음, 준비할 것은 그대로 */
    fun closePrepNoteSheet() {
        mutableUiState.update { it.copy(isPrepNoteSheetOpen = false) }
    }

    /** 시트의 [추가하기], 적은 글을 준비할 것 칸에 넣고 시트를 닫음, 최대 글자 수를 넘는 글자는 받지 않음 */
    fun applyPrepNote(note: String) {
        mutableUiState.update {
            it.copy(prepNote = note.take(VisitScheduleLimits.PREP_NOTE_MAX_LENGTH), isPrepNoteSheetOpen = false)
        }
    }

    /** [뒤로], 입력이 있으면 나가기 확인 팝업을 띄우고 참을 돌려주며 없으면 거짓 */
    fun requestLeave(): Boolean {
        if (!mutableUiState.value.hasInput) return false
        mutableUiState.update { it.copy(isLeaveDialogOpen = true) }
        return true
    }

    /** 나가기 확인 팝업의 [취소]나 바깥, 팝업만 닫고 입력 유지 */
    fun dismissLeaveDialog() {
        mutableUiState.update { it.copy(isLeaveDialogOpen = false) }
    }

    /** [일정 저장], 병원 또는 진료과와 방문일을 채웠을 때만 저장 */
    fun save() {
        val state = mutableUiState.value
        if (!state.canSave) return
        val date = state.date ?: return
        mutableUiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val schedule =
                VisitSchedule(
                    hospitalText = state.hospitalText,
                    date = date,
                    time = state.time,
                    disease = state.disease,
                    customDiseaseName = state.customDiseaseName,
                    prepNote = state.prepNote,
                )
            val event =
                when (val result = visitRepository.createVisitSchedule(schedule)) {
                    is ApiResult.Success -> VisitScheduleInputEvent.Created(result.data)
                    else -> VisitScheduleInputEvent.SaveFailed
                }
            mutableUiState.update { it.copy(isSaving = false) }
            eventChannel.send(event)
        }
    }
}
