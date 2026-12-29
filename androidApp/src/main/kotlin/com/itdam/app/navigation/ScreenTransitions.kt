package com.itdam.app.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import kotlin.math.roundToInt
import kotlin.reflect.KClass

/** 화면이 바뀔 때의 효과 */
internal enum class ScreenTransition {
    /** 새 화면이 오른쪽에서 들어오고, 뒤로 가면 오른쪽으로 나감 */
    SLIDE,

    /** 앞뒤 관계가 없는 이동, 짧게 흐려지며 바뀜 */
    FADE,
}

/**
 * [from]에서 [to]로 갈 때의 효과, [distinctRoutes]에 없는 화면은 null
 * 쌓인 화면을 지우고 여는 첫 화면 · 홈 · 로그인과, 한 페이지 안의 두 탭인 04-01 · 04-02는 돌아갈 앞 화면이 없어 밀지 않음
 */
internal fun screenTransitionOf(
    from: KClass<out ItdamRoute>?,
    to: KClass<out ItdamRoute>?,
    isBack: Boolean,
): ScreenTransition {
    val isStart = from == StartRoute::class || to == StartRoute::class
    val isTabSwitch = from in medicationTabRoutes && to in medicationTabRoutes
    val isClearingStack = !isBack && (to == HomeRoute::class || to == LoginRoute::class)
    return if (isStart || isTabSwitch || isClearingStack) ScreenTransition.FADE else ScreenTransition.SLIDE
}

/** 새로 여는 화면이 들어오는 효과 */
internal fun AnimatedContentTransitionScope<NavBackStackEntry>.openEnter(): EnterTransition =
    when (transition(isBack = false)) {
        ScreenTransition.SLIDE -> slideInHorizontally(tween(SLIDE_DURATION_MS)) { width -> width }
        ScreenTransition.FADE -> fadeIn(tween(FADE_DURATION_MS))
    }

/** 새 화면에 덮이는 화면의 효과 */
internal fun AnimatedContentTransitionScope<NavBackStackEntry>.openExit(): ExitTransition =
    when (transition(isBack = false)) {
        ScreenTransition.SLIDE -> slideOutHorizontally(tween(SLIDE_DURATION_MS)) { width -> -coveredOffset(width) }
        ScreenTransition.FADE -> fadeOut(tween(FADE_DURATION_MS))
    }

/** 뒤로 갈 때 다시 보이는 앞 화면의 효과 */
internal fun AnimatedContentTransitionScope<NavBackStackEntry>.backEnter(): EnterTransition =
    when (transition(isBack = true)) {
        ScreenTransition.SLIDE -> backSlideIn(FastOutSlowInEasing)
        ScreenTransition.FADE -> fadeIn(tween(FADE_DURATION_MS))
    }

/** 뒤로 갈 때 떠나는 화면의 효과 */
internal fun AnimatedContentTransitionScope<NavBackStackEntry>.backExit(): ExitTransition =
    when (transition(isBack = true)) {
        ScreenTransition.SLIDE -> backSlideOut(FastOutSlowInEasing)
        ScreenTransition.FADE -> fadeOut(tween(FADE_DURATION_MS))
    }

/** 밀어서 뒤로 가는 동안 드러나는 앞 화면의 효과, 손가락과 같은 빠르기로 움직이도록 일정한 속도 사용 */
internal fun swipeBackEnter(): EnterTransition = backSlideIn(LinearEasing)

/** 밀어서 뒤로 가는 동안 손가락을 따라 나가는 화면의 효과 */
internal fun swipeBackExit(): ExitTransition = backSlideOut(LinearEasing)

private fun backSlideIn(easing: Easing): EnterTransition =
    slideInHorizontally(tween(SLIDE_DURATION_MS, easing = easing)) { width -> -coveredOffset(width) }

private fun backSlideOut(easing: Easing): ExitTransition =
    slideOutHorizontally(tween(SLIDE_DURATION_MS, easing = easing)) { width -> width }

private fun AnimatedContentTransitionScope<NavBackStackEntry>.transition(isBack: Boolean): ScreenTransition =
    screenTransitionOf(from = initialState.destination.distinctRoute(), to = targetState.destination.distinctRoute(), isBack = isBack)

private fun NavDestination.distinctRoute(): KClass<out ItdamRoute>? = distinctRoutes.firstOrNull { hasRoute(it) }

private fun coveredOffset(width: Int): Int = (width * COVERED_OFFSET_RATIO).roundToInt()

private val medicationTabRoutes: List<KClass<out ItdamRoute>> = listOf(MedicationRecordRoute::class, MedicationListRoute::class)

/** 전환 효과를 고를 때 따로 보는 화면 */
private val distinctRoutes: List<KClass<out ItdamRoute>> =
    listOf(StartRoute::class, LoginRoute::class, HomeRoute::class) + medicationTabRoutes

private const val SLIDE_DURATION_MS = 300
private const val FADE_DURATION_MS = 200

/** 덮이는 화면이 왼쪽으로 밀리는 거리, 화면 너비 대비 */
private const val COVERED_OFFSET_RATIO = 0.3f
