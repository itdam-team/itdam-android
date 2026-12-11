// 임시 — 화면정의서에 뒤로 규칙 나오면 교체.
// 화면정의서에는 "뒤로: 들어온 화면으로 돌아감"만 있어 나머지는 2026-12-11에 안드로이드 관례로 정했다.
// - 시작 화면 → 첫 화면, 로그인 · 가입 완료 → 홈, 로그아웃 · 탈퇴 → 로그인은 쌓인 화면을 모두 지운다.
// - 가려는 화면이 이미 쌓여 있으면 새로 쌓지 않고 그 화면까지 되돌아간다. 홈도 같다.
// - 건강 카드 탭에서 뒤로는 홈 탭, 홈 탭에서 뒤로는 앱 나가기. 그 밖은 들어온 화면으로 돌아간다.
// - 04-01 복약 기록과 04-02 먹는 약은 한 페이지 안의 두 탭이라 서로 바꿔 끼운다.
package com.itdam.app.navigation

import androidx.navigation.NavController

/** 쌓인 화면을 모두 지우고 [route]로 간다. 뒤로 가기로 돌아올 곳이 없다. */
internal fun NavController.navigateClearingAll(route: ItdamRoute) {
    navigate(route) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}

/** [route]가 이미 쌓여 있으면 그 화면까지 되돌아가고, 없으면 새로 쌓는다. */
internal fun NavController.navigateOrReturn(route: ItdamRoute) {
    if (!popBackStack(route, inclusive = false)) {
        navigate(route) { launchSingleTop = true }
    }
}

/** 홈이 쌓여 있으면 홈까지 되돌아가고, 가입을 막 마쳐 홈이 없으면 쌓인 화면을 모두 지우고 홈으로 간다. */
internal fun NavController.navigateToHome() {
    if (!popBackStack(HomeRoute, inclusive = false)) {
        navigateClearingAll(HomeRoute)
    }
}

/** 지금 화면을 [route]로 바꿔 끼운다. 뒤로 가기는 지금 화면이 들어온 화면으로 간다. */
internal fun NavController.replaceCurrent(route: ItdamRoute) {
    val currentId = currentDestination?.id ?: return
    navigate(route) {
        popUpTo(currentId) { inclusive = true }
        launchSingleTop = true
    }
}
