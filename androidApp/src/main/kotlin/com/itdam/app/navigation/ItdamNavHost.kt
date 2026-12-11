package com.itdam.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

/** 앱 전체의 화면 이동. 시작 화면에서 가입 단계를 확인해 첫 화면으로 보낸다. */
@Composable
internal fun ItdamNavHost(
    signupStageHolder: SignupStageHolder,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = StartRoute, modifier = modifier) {
        composable<StartRoute> {
            LaunchedEffect(Unit) {
                navController.navigateClearingAll(resolveStartRoute(signupStageHolder.stage))
            }
        }
        signupGraph(navController)
        homeGraph(navController)
        visitGraph(navController)
        medicationGraph(navController)
        healthCardGraph(navController)
        settingsGraph(navController)
    }
}
