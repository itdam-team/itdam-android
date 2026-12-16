package com.itdam.app.feature.signup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.today
import com.itdam.app.domain.model.AboBloodType
import com.itdam.app.domain.model.BasicInfo
import com.itdam.app.domain.model.Gender
import com.itdam.app.domain.model.RhType
import com.itdam.app.domain.repository.SignupRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** 01-03 기본 정보 입력, 이름 · 생년월일 · 성별 · 혈액형 입력과 [다음으로] 저장 처리 */
internal class BasicInfoViewModel(
    private val signupRepository: SignupRepository,
    timeProvider: TimeProvider,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(BasicInfoUiState(today = timeProvider.today()))
    val uiState: StateFlow<BasicInfoUiState> = mutableUiState.asStateFlow()

    private val eventChannel = Channel<BasicInfoEvent>(Channel.BUFFERED)
    val events: Flow<BasicInfoEvent> = eventChannel.receiveAsFlow()

    /** 이름 칸 입력 */
    fun changeName(name: String) {
        mutableUiState.update { it.copy(name = name) }
    }

    /** 생년월일 칸을 눌러 달력을 엶 */
    fun openCalendar() {
        mutableUiState.update { it.copy(isCalendarOpen = true) }
    }

    /** [닫기]나 바깥을 눌러 달력을 닫음, 생년월일은 그대로 */
    fun closeCalendar() {
        mutableUiState.update { it.copy(isCalendarOpen = false) }
    }

    /** 달력의 [선택 완료], 오늘 뒤 날짜는 넣지 않음 */
    fun selectBirthDate(date: LocalDate) {
        mutableUiState.update { state ->
            if (date > state.today) state else state.copy(birthDate = date, isCalendarOpen = false)
        }
    }

    /** 성별 칩, 남 · 여 중 하나 */
    fun selectGender(gender: Gender) {
        mutableUiState.update { it.copy(gender = gender) }
    }

    /** ABO 칩, 고른 칩을 다시 누르면 풀림 (2026-12-14 사용자 결정) */
    fun toggleAboBloodType(type: AboBloodType) {
        mutableUiState.update { it.copy(aboBloodType = if (it.aboBloodType == type) null else type) }
    }

    /** Rh 칩, 고른 칩을 다시 누르면 풀림 (ABO 칩과 같게, 2026-12-16 사용자 결정) */
    fun toggleRhType(type: RhType) {
        mutableUiState.update { it.copy(rhType = if (it.rhType == type) null else type) }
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

    /** [다음으로], 필수 칸을 채웠을 때만 저장 */
    fun submit() {
        val state = mutableUiState.value
        if (!state.canSubmit) return
        val birthDate = state.birthDate ?: return
        val gender = state.gender ?: return
        mutableUiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val info =
                BasicInfo(
                    name = state.name.trim(),
                    birthDate = birthDate,
                    gender = gender,
                    aboBloodType = state.aboBloodType,
                    rhType = state.rhType,
                )
            val event =
                when (signupRepository.saveBasicInfo(info)) {
                    is ApiResult.Success -> BasicInfoEvent.Saved
                    else -> BasicInfoEvent.SaveFailed
                }
            mutableUiState.update { it.copy(isSaving = false) }
            eventChannel.send(event)
        }
    }
}
