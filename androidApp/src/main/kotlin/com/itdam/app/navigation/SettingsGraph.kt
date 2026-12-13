package com.itdam.app.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

/** 06 설정 묶음의 화면 이동 */
internal fun NavGraphBuilder.settingsGraph(navController: NavController) {
    composable<MoreRoute> {
        // 06-01의 "동의 내역 · 철회"는 화면정의서에 갈 화면이 아직 없어 버튼 미표시
        PlaceholderScreen(
            info = ScreenInfo.MORE,
            actions =
                listOf(
                    PlaceholderAction(EDIT_BASIC_INFO, ScreenInfo.BASIC_INFO_EDIT) {
                        navController.navigateOrReturn(BasicInfoEditRoute)
                    },
                    PlaceholderAction(HEALTH_CARD_SHARING, ScreenInfo.HEALTH_CARD_SHARING) {
                        navController.navigateOrReturn(HealthCardSharingRoute)
                    },
                    PlaceholderAction(NOTIFICATION_SETTINGS, ScreenInfo.NOTIFICATION_SETTINGS) {
                        navController.navigateOrReturn(NotificationSettingsRoute)
                    },
                ),
        )
    }
    composable<BasicInfoEditRoute> {
        PlaceholderScreen(
            info = ScreenInfo.BASIC_INFO_EDIT,
            actions =
                listOf(
                    PlaceholderAction(LOGOUT, ScreenInfo.LOGIN) { navController.navigateClearingAll(LoginRoute) },
                    PlaceholderAction(WITHDRAW, ScreenInfo.LOGIN) { navController.navigateClearingAll(LoginRoute) },
                    PlaceholderAction(SAVE, ScreenInfo.MORE) { navController.navigateOrReturn(MoreRoute) },
                ),
        )
    }
    composable<NotificationSettingsRoute> {
        // 화면정의서에 다른 화면으로 가는 버튼 없음, 뒤로 가기로만 나감
        PlaceholderScreen(info = ScreenInfo.NOTIFICATION_SETTINGS, actions = emptyList())
    }
    composable<NotificationsRoute> {
        PlaceholderScreen(
            info = ScreenInfo.NOTIFICATIONS,
            actions =
                listOf(
                    PlaceholderAction(NOTIFICATION_ITEM, ScreenInfo.HOME) { navController.navigateToHome() },
                    PlaceholderAction(REJECT_TO_SETTINGS, ScreenInfo.NOTIFICATION_SETTINGS) {
                        navController.navigateOrReturn(NotificationSettingsRoute)
                    },
                ),
        )
    }
}

private const val EDIT_BASIC_INFO = "기본 정보 수정"
private const val HEALTH_CARD_SHARING = "건강 카드 공개 설정"
private const val NOTIFICATION_SETTINGS = "알림 설정"
private const val LOGOUT = "로그아웃"
private const val WITHDRAW = "탈퇴하기"
private const val SAVE = "저장하기"
private const val NOTIFICATION_ITEM = "알림 항목"
private const val REJECT_TO_SETTINGS = "[수신 거부 : 환경설정]"
