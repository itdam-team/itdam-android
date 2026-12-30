package com.itdam.app.navigation

import com.itdam.app.domain.model.SignupStage

/** 시작 화면이 보낼 첫 화면의 라우트와 화면 번호 · 이름 */
internal data class StartDestination(
    val route: ItdamRoute,
    val info: ScreenInfo,
)

/**
 * 가입 단계별 첫 화면, 시작 화면과 debug 가입 단계 화면이 함께 사용
 * 01-01 로그인의 "가입을 끝내지 못한 계정은 마지막으로 작성하던 단계에서 이어짐" 기준
 */
internal fun startDestinationOf(stage: SignupStage): StartDestination =
    when (stage) {
        SignupStage.NOT_LOGGED_IN -> StartDestination(LoginRoute, ScreenInfo.LOGIN)
        SignupStage.CONSENT_PENDING -> StartDestination(ServiceConsentRoute, ScreenInfo.SERVICE_CONSENT)
        SignupStage.BASIC_INFO_PENDING -> StartDestination(BasicInfoInputRoute, ScreenInfo.BASIC_INFO_INPUT)
        SignupStage.COMPLETED -> StartDestination(HomeRoute, ScreenInfo.HOME)
    }

/** 가입 단계로 시작 화면에서 보낼 첫 화면 결정 */
internal fun resolveStartRoute(stage: SignupStage): ItdamRoute = startDestinationOf(stage).route
