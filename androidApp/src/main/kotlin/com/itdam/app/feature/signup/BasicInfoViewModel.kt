package com.itdam.app.feature.signup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.today
import com.itdam.app.domain.repository.SignupRepository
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

/** 01-03 기본 정보 입력, 저장한 값 불러오기와 이름 · 생년월일 · 성별 · 혈액형 입력, [다음으로] 저장 처리 */
internal class BasicInfoViewModel(
    private val signupRepository: SignupRepository,
    timeProvider: TimeProvider,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(BasicInfoUiState(today = timeProvider.today()))
    val uiState: StateFlow<BasicInfoUiState> = mutableUiState.asStateFlow()

    private val eventChannel = Channel<BasicInfoEvent>(Channel.BUFFERED)
    val events: Flow<BasicInfoEvent> = eventChannel.receiveAsFlow()

    init {
        load()
    }

    /**
     * 저장한 기본 정보 조회, 처음 가입이면 빈 칸으로 엶
     * 불러오지 못했을 때 빈 칸으로 열면 저장한 값을 덮어쓸 수 있어 다시 시도 화면을 보여 줌
     */
    fun load() {
        mutableUiState.update { it.copy(loadState = LoadState.Loading) }
        viewModelScope.launch {
            val result = signupRepository.getBasicInfo()
            mutableUiState.update {
                if (result is ApiResult.Success) {
                    val form = result.data?.toForm() ?: BasicInfoForm()
                    it.copy(loadState = LoadState.Loaded, savedForm = form, form = form)
                } else {
                    it.copy(loadState = LoadState.LoadFailed)
                }
            }
        }
    }

    /** 이름 · 성별 · 혈액형 칸 입력, [change]를 최신 값에 적용 */
    fun changeForm(change: (BasicInfoForm) -> BasicInfoForm) {
        updateInput { it.copy(form = change(it.form)) }
    }

    /** 생년월일 칸을 눌러 달력을 엶 */
    fun openCalendar() {
        updateInput { it.copy(isCalendarOpen = true) }
    }

    /** [닫기]나 바깥을 눌러 달력을 닫음, 생년월일은 그대로 */
    fun closeCalendar() {
        mutableUiState.update { it.copy(isCalendarOpen = false) }
    }

    /** 달력의 [선택 완료], 오늘 뒤 날짜는 넣지 않음 */
    fun selectBirthDate(date: LocalDate) {
        updateInput { state ->
            if (date > state.today) state else state.copy(form = state.form.copy(birthDate = date), isCalendarOpen = false)
        }
    }

    /**
     * [뒤로], 저장하지 않은 입력이 있으면 나가기 확인 팝업을 띄우고 참을 돌려주며 없으면 거짓
     * 저장 중에 나가면 저장이 취소될 수 있어, 팝업 없이 참을 돌려주고 화면에 머묾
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

    /** [다음으로], 필수 칸을 채웠을 때만 저장, 나가기 확인 팝업이 열려 있으면 저장하지 않음 */
    fun submit() {
        val state = mutableUiState.value
        if (!state.canSubmit || state.isLeaveDialogOpen) return
        val info = state.form.toBasicInfo() ?: return
        mutableUiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val event =
                when (signupRepository.saveBasicInfo(info)) {
                    is ApiResult.Success -> {
                        mutableUiState.update { it.copy(savedForm = it.form) }
                        BasicInfoEvent.Saved
                    }

                    else -> {
                        BasicInfoEvent.SaveFailed
                    }
                }
            mutableUiState.update { it.copy(isSaving = false) }
            eventChannel.send(event)
        }
    }

    // 저장 중에 고친 값은 저장되지 않으므로, 저장이 끝날 때까지 입력을 받지 않음
    private fun updateInput(change: (BasicInfoUiState) -> BasicInfoUiState) {
        mutableUiState.update { state -> if (state.isSaving) state else change(state) }
    }
}
