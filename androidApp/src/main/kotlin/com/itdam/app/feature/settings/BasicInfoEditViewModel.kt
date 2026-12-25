package com.itdam.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.today
import com.itdam.app.domain.repository.AuthRepository
import com.itdam.app.domain.repository.SignupRepository
import com.itdam.app.feature.questionnaire.LoadState
import com.itdam.app.feature.signup.BasicInfoForm
import com.itdam.app.feature.signup.toForm
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** 06-02 정보수정, 기본 정보를 불러와 고쳐 저장하고 로그아웃 · 탈퇴 처리 */
internal class BasicInfoEditViewModel(
    private val signupRepository: SignupRepository,
    private val authRepository: AuthRepository,
    timeProvider: TimeProvider,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(BasicInfoEditUiState(today = timeProvider.today()))
    val uiState: StateFlow<BasicInfoEditUiState> = mutableUiState.asStateFlow()

    private val eventChannel = Channel<BasicInfoEditEvent>(Channel.BUFFERED)
    val events: Flow<BasicInfoEditEvent> = eventChannel.receiveAsFlow()

    init {
        load()
    }

    /** 저장한 기본 정보 조회, 불러오지 못하면 다시 시도 화면 */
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

    /** [뒤로], 저장 중이거나 고친 값이 있으면 참을 돌려주고 머묾, 고친 값이 있을 때만 나가기 확인 팝업 표시 */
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

    /** [로그아웃] · [탈퇴하기], 확인 팝업을 띄움 */
    fun requestAccountAction(dialog: AccountDialog) {
        if (mutableUiState.value.isSaving) return
        mutableUiState.update { it.copy(accountDialog = dialog) }
    }

    /** 로그아웃 · 탈퇴 확인 팝업의 [취소]나 바깥, 팝업만 닫음 */
    fun dismissAccountDialog() {
        mutableUiState.update { it.copy(accountDialog = null) }
    }

    /** 로그아웃 확인 팝업의 [로그아웃] */
    fun logout() {
        dismissAccountDialog()
        submit(success = BasicInfoEditEvent.SignedOut, failure = BasicInfoEditEvent.LogoutFailed) { authRepository.logout() }
    }

    /** 탈퇴 확인 팝업의 [탈퇴하기] */
    fun withdraw() {
        dismissAccountDialog()
        submit(success = BasicInfoEditEvent.SignedOut, failure = BasicInfoEditEvent.WithdrawFailed) { authRepository.withdraw() }
    }

    /** [저장하기], 필수 칸이 채워졌을 때만 저장, 나가기 확인 팝업이 열려 있으면 저장하지 않음 */
    fun save() {
        val state = mutableUiState.value
        if (!state.canSave || state.isLeaveDialogOpen) return
        val info = state.form.toBasicInfo() ?: return
        submit(success = BasicInfoEditEvent.Saved, failure = BasicInfoEditEvent.SaveFailed) { signupRepository.saveBasicInfo(info) }
    }

    // 저장 중에 고친 값은 저장되지 않으므로, 저장이나 로그아웃 · 탈퇴가 끝날 때까지 입력을 받지 않음
    private fun updateInput(change: (BasicInfoEditUiState) -> BasicInfoEditUiState) {
        mutableUiState.update { state -> if (state.isSaving) state else change(state) }
    }

    // 성공하면 화면을 떠날 때까지 저장 중으로 두어 두 번 처리되지 않게 하고, 실패하면 다시 누를 수 있게 켬
    private fun submit(
        success: BasicInfoEditEvent,
        failure: BasicInfoEditEvent,
        request: suspend () -> ApiResult<Unit>,
    ) {
        if (mutableUiState.value.isSaving) return
        mutableUiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val isDone = request() is ApiResult.Success
            if (!isDone) mutableUiState.update { it.copy(isSaving = false) }
            eventChannel.send(if (isDone) success else failure)
        }
    }
}
