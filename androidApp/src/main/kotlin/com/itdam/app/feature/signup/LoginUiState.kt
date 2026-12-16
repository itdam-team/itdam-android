package com.itdam.app.feature.signup

import com.itdam.app.domain.model.SignupStage

/** 01-01 로그인 화면 상태, 로그인 처리 중에는 버튼을 막음, [openedTerm]이 있으면 그 약관의 전문 시트를 엶 */
internal data class LoginUiState(
    val isLoggingIn: Boolean = false,
    val openedTerm: ConsentTerm? = null,
)

/** 01-01 로그인 화면에 한 번만 전하는 일 */
internal sealed interface LoginEvent {
    /** 로그인을 마쳐 가입 단계에 맞는 화면으로 이동 */
    data class LoggedIn(
        val stage: SignupStage,
    ) : LoginEvent

    /** 인증에 실패해 이 화면에 머물고 토스트 표시 */
    data object LoginFailed : LoginEvent

    /** 연결이 끊겨 이 화면에 머물고 토스트 표시 */
    data object NoConnection : LoginEvent
}
