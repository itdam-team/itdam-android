package com.itdam.app.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.itdam.app.feature.healthcard.HealthCardSharingScreen

/** 05 건강 카드 묶음의 화면 이동, 05-01 건강 카드는 02-01 홈의 시트라 05-03만 라우트 */
internal fun NavGraphBuilder.healthCardGraph(navController: NavController) {
    composable<HealthCardSharingRoute> { entry ->
        HealthCardSharingScreen(onBack = { navController.leave(entry) })
    }
}
