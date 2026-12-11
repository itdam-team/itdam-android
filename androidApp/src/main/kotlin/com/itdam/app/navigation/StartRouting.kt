package com.itdam.app.navigation

/**
 * 시작 화면에서 보낼 첫 화면을 가입 단계로 정한다.
 * 01-01 로그인의 "가입을 끝내지 못한 계정은 마지막으로 작성하던 단계에서 이어짐"을 따른다.
 */
internal fun resolveStartRoute(stage: SignupStage): ItdamRoute =
    when (stage) {
        SignupStage.NOT_LOGGED_IN -> LoginRoute
        SignupStage.CONSENT_PENDING -> ServiceConsentRoute
        SignupStage.BASIC_INFO_PENDING -> BasicInfoInputRoute
        SignupStage.COMPLETED -> HomeRoute
    }
