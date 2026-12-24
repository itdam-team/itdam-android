package com.itdam.app.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.itdam.app.feature.settings.MoreScreen

/** 06 설정 묶음의 화면 이동 */
internal fun NavGraphBuilder.settingsGraph(navController: NavController) {
    composable<MoreRoute> { entry ->
        MoreScreen(
            onEditBasicInfo = { navController.navigateOrReturn(BasicInfoEditRoute) },
            onOpenSharingSettings = { navController.navigateOrReturn(HealthCardSharingRoute) },
            onOpenNotificationSettings = { navController.navigateOrReturn(NotificationSettingsRoute) },
            onBack = { navController.leave(entry) },
            footer = { DebugSignupStageButton() },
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

private const val LOGOUT = "로그아웃"
private const val WITHDRAW = "탈퇴하기"
private const val SAVE = "저장하기"
private const val NOTIFICATION_ITEM = "알림 항목"
private const val REJECT_TO_SETTINGS = "[수신 거부 : 환경설정]"
