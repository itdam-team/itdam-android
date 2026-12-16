package com.itdam.app.feature.signup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.LoginProvider
import com.itdam.app.domain.repository.AuthRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 01-01 로그인, 고른 계정으로 로그인하고 가입 단계를 받아 다음 화면을 알림 */
internal class LoginViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = mutableUiState.asStateFlow()

    private val eventChannel = Channel<LoginEvent>(Channel.BUFFERED)
    val events: Flow<LoginEvent> = eventChannel.receiveAsFlow()

    /** 버튼 아래 약관 링크, 01-02와 같은 전문 시트를 엶 */
    fun openFullText(term: ConsentTerm) {
        mutableUiState.update { it.copy(openedTerm = term) }
    }

    /** 전문 시트의 × 닫기나 바깥 누름 */
    fun closeFullText() {
        mutableUiState.update { it.copy(openedTerm = null) }
    }

    /** [카카오로 계속하기] · [Google로 계속하기], 처리 중에 다시 누르면 무시 */
    fun login(provider: LoginProvider) {
        if (mutableUiState.value.isLoggingIn) return
        mutableUiState.update { it.copy(isLoggingIn = true) }
        viewModelScope.launch {
            val event =
                when (val result = authRepository.login(provider)) {
                    is ApiResult.Success -> LoginEvent.LoggedIn(result.data)
                    is ApiResult.NetworkError -> LoginEvent.NoConnection
                    is ApiResult.ServerError, is ApiResult.UnknownError -> LoginEvent.LoginFailed
                }
            mutableUiState.update { it.copy(isLoggingIn = false) }
            eventChannel.send(event)
        }
    }
}
