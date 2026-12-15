package com.itdam.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.itdam.app.BuildConfig
import com.itdam.app.data.fake.FakeAccount
import org.koin.compose.koinInject

/** 앱 전체의 화면 이동, 시작 화면에서 가입 단계를 확인해 첫 화면으로 이동 */
@Composable
internal fun ItdamNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val openDebugSignupStage: (() -> Unit)? =
        if (BuildConfig.DEBUG) {
            { navController.navigateOrReturn(DebugSignupStageRoute) }
        } else {
            null
        }

    CompositionLocalProvider(LocalOpenDebugSignupStage provides openDebugSignupStage) {
        NavHost(navController = navController, startDestination = StartRoute, modifier = modifier) {
            composable<StartRoute> {
                StartScreen(onStageLoaded = { stage -> navController.navigateFromStart(resolveStartRoute(stage)) })
            }
            signupGraph(navController)
            homeGraph(navController)
            visitGraph(navController)
            medicationGraph(navController)
            healthCardGraph(navController)
            settingsGraph(navController)

            // 임시 - 가짜 저장소를 실제 저장소로 바꿀 때 가짜 계정을 쓰는 이 debug 화면도 함께 교체
            if (BuildConfig.DEBUG) {
                composable<DebugSignupStageRoute> {
                    val fakeAccount: FakeAccount = koinInject()
                    DebugSignupStageScreen(
                        currentStage = fakeAccount.currentStage,
                        onStageSelected = { stage ->
                            fakeAccount.changeStage(stage)
                            navController.navigateClearingAll(StartRoute)
                        },
                    )
                }
            }
        }
    }
}
