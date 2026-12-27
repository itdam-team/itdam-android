package com.itdam.app.feature.signup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.LoginProvider
import com.itdam.app.domain.repository.AuthRepository
import com.itdam.app.platform.SocialTokenProvider
import com.itdam.app.platform.SocialTokenResult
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
    private val socialTokenProvider: SocialTokenProvider,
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

    /**
     * [카카오로 계속하기] · [Google로 계속하기], 계정 인증을 마치면 서버에 로그인
     * 처리 중에 다시 누르면 무시하고, 인증 창을 닫거나 취소하면 알리는 것 없이 이 화면에 머묾
     */
    fun login(provider: LoginProvider) {
        if (mutableUiState.value.isLoggingIn) return
        mutableUiState.update { it.copy(isLoggingIn = true) }
        viewModelScope.launch {
            val event =
                when (val result = socialTokenProvider.requestToken(provider)) {
                    is SocialTokenResult.Success -> loginToServer(provider, result.token)
                    SocialTokenResult.Cancelled -> null
                    SocialTokenResult.NetworkError -> LoginEvent.NoConnection
                    SocialTokenResult.Failed -> LoginEvent.LoginFailed
                }
            // 성공했을 때 먼저 풀면 이동하기 전에 버튼이 다시 눌려 다음 화면 위에 인증 창이 열림
            if (event !is LoginEvent.LoggedIn) finishLogin()
            if (event != null) eventChannel.send(event)
        }
    }

    /** 로그인 처리를 끝내고 버튼을 다시 누를 수 있게 함, 로그인에 성공했으면 다음 화면으로 이동한 뒤에 부름 */
    fun finishLogin() {
        mutableUiState.update { it.copy(isLoggingIn = false) }
    }

    private suspend fun loginToServer(
        provider: LoginProvider,
        token: String,
    ): LoginEvent =
        try {
            when (val result = authRepository.login(provider, token)) {
                is ApiResult.Success -> LoginEvent.LoggedIn(result.data)
                is ApiResult.NetworkError -> LoginEvent.NoConnection
                is ApiResult.ServerError, is ApiResult.UnknownError -> LoginEvent.LoginFailed
            }
        } finally {
            // 서버 로그인에 한 번만 쓰므로 성공하든 실패하든, 기다리다 화면을 떠나든 남기지 않음
            socialTokenProvider.discardToken(provider)
        }
}
