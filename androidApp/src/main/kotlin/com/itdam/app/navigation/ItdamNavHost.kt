package com.itdam.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.itdam.app.BuildConfig
import com.itdam.app.core.auth.SessionExpirationNotifier
import com.itdam.app.core.auth.SignupStageMismatchNotifier
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.today
import com.itdam.app.data.fake.FakeAccount
import com.itdam.app.data.fake.FakeEnvelopeReadRepository
import com.itdam.app.domain.repository.AuthRepository
import com.itdam.app.domain.repository.EnvelopeReadRepository
import com.itdam.app.domain.rule.notificationHomeDate
import com.itdam.app.platform.OpenedPush
import com.itdam.app.platform.PushTokenRegistrar
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import org.koin.compose.koinInject

/** debug 가입 단계 화면은 mock 저장소의 가짜 계정을 바꾸므로 debug 빌드이면서 mock 저장소일 때만 사용 */
private val showsDebugSignupStage: Boolean = BuildConfig.DEBUG && BuildConfig.USE_MOCK

/** 앱 전체의 화면 이동, 시작 화면에서 가입 단계를 확인해 첫 화면으로 이동, 로그인이 풀리면 01-01로, 가입을 마치지 않았으면 남은 가입 화면으로 이동 */
@Composable
internal fun ItdamNavHost(
    modifier: Modifier = Modifier,
    sessionExpirationNotifier: SessionExpirationNotifier = koinInject(),
    signupStageMismatchNotifier: SignupStageMismatchNotifier = koinInject(),
    authRepository: AuthRepository = koinInject(),
    pushTokenRegistrar: PushTokenRegistrar = koinInject(),
    openedPush: OpenedPush = koinInject(),
    timeProvider: TimeProvider = koinInject(),
) {
    val navController = rememberNavController()
    LaunchedEffect(navController, sessionExpirationNotifier) {
        sessionExpirationNotifier.events.collect { navController.navigateToExpiredLogin() }
    }
    LaunchedEffect(navController, signupStageMismatchNotifier) {
        signupStageMismatchNotifier.events.collect { stage -> navController.navigateToRemainingSignup(stage) }
    }
    // 되살아난 화면은 시작 화면을 거치지 않고, 화면이 없는 동안의 로그인 풀림은 듣지 못하므로 화면이 만들어질 때 한 번 확인
    LaunchedEffect(navController, authRepository) {
        if (!authRepository.hasStoredLogin()) navController.navigateToExpiredLogin()
    }
    // 앱을 쓰지 않는 동안 바뀐 토큰도 서버에 남도록 켤 때마다 등록
    LaunchedEffect(pushTokenRegistrar) { pushTokenRegistrar.register() }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(navController, openedPush, lifecycleOwner) {
        // 닫히는 중인 앞 화면이 먼저 가져가지 않도록 보고 있는 화면에서만 따라감
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            openedPush.message.filterNotNull().collect { message ->
                // 푸시를 눌러 앱을 새로 켰으면 시작 화면이 첫 화면을 정한 뒤에 따라감
                navController.currentBackStackEntryFlow.first { !it.destination.hasRoute<StartRoute>() }
                if (!openedPush.isHeld) {
                    navController.navigateFromPush(notificationHomeDate(message.kind, message.targetDate, timeProvider.today()))
                }
                openedPush.finish(message)
            }
        }
    }
    val openDebugSignupStage: (() -> Unit)? =
        if (showsDebugSignupStage) {
            { navController.navigateOrReturn(DebugSignupStageRoute) }
        } else {
            null
        }

    CompositionLocalProvider(LocalOpenDebugSignupStage provides openDebugSignupStage) {
        NavHost(
            navController = navController,
            startDestination = StartRoute,
            modifier = modifier.ignoreTouchesWhileMoving(navController),
            enterTransition = { openEnter() },
            exitTransition = { openExit() },
            popEnterTransition = { backEnter() },
            popExitTransition = { backExit() },
            predictivePopEnterTransition = { swipeBackEnter() },
            predictivePopExitTransition = { swipeBackExit() },
        ) {
            composable<StartRoute> {
                StartScreen(onStageLoaded = { stage -> navController.navigateFromStart(resolveStartRoute(stage)) })
            }
            signupGraph(navController, onLoggedIn = pushTokenRegistrar::register)
            homeGraph(navController)
            visitGraph(navController)
            medicationGraph(navController)
            healthCardGraph(navController)
            settingsGraph(navController)

            if (showsDebugSignupStage) {
                composable<DebugSignupStageRoute> {
                    val fakeAccount: FakeAccount = koinInject()
                    val envelopeReadRepository: EnvelopeReadRepository = koinInject()
                    val fakeEnvelopeRead = envelopeReadRepository as? FakeEnvelopeReadRepository
                    DebugSignupStageScreen(
                        currentStage = fakeAccount.currentStage,
                        onStageSelected = { stage ->
                            fakeAccount.changeStage(stage)
                            navController.navigateClearingAll(StartRoute)
                        },
                        failsEnvelopeRead = fakeEnvelopeRead?.isFailing ?: false,
                        onFailsEnvelopeReadChange = { isFailing -> fakeEnvelopeRead?.isFailing = isFailing },
                    )
                }
            }
        }
    }
}
