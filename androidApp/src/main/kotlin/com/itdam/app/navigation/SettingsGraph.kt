package com.itdam.app.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.itdam.app.feature.settings.BasicInfoEditScreen
import com.itdam.app.feature.settings.MoreScreen
import com.itdam.app.feature.settings.NotificationSettingsScreen
import com.itdam.app.feature.settings.NotificationsScreen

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
    composable<BasicInfoEditRoute> { entry ->
        BasicInfoEditScreen(
            onSaved = { navController.navigateOrReturn(MoreRoute) },
            onSignedOut = { navController.navigateClearingAll(LoginRoute) },
            onBack = { navController.leave(entry) },
        )
    }
    composable<NotificationSettingsRoute> { entry ->
        NotificationSettingsScreen(onBack = { navController.leave(entry) })
    }
    composable<NotificationsRoute> { entry ->
        NotificationsScreen(
            onOpenHome = { date -> navController.navigateToHome(selectedDate = date) },
            onOpenNotificationSettings = { navController.navigateOrReturn(NotificationSettingsRoute) },
            onBack = { navController.leave(entry) },
        )
    }
}
