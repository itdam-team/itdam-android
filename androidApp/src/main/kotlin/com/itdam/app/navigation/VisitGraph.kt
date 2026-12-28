package com.itdam.app.navigation

import androidx.activity.compose.BackHandler
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.itdam.app.domain.rule.VisitCardAction
import com.itdam.app.domain.rule.isPast
import com.itdam.app.feature.visit.CheatSheetScreen
import com.itdam.app.feature.visit.VisitDoneScreen
import com.itdam.app.feature.visit.VisitListScreen
import com.itdam.app.feature.visit.VisitScheduleDoneScreen
import com.itdam.app.feature.visit.VisitScheduleInputScreen
import com.itdam.app.feature.visit.VisitSelectScreen
import com.itdam.app.feature.visit.VisitSummaryScreen
import com.itdam.app.feature.visit.opensCheatSheetWritingAhead

/** 03 진료 묶음의 화면 이동 */
internal fun NavGraphBuilder.visitGraph(navController: NavController) {
    composable<VisitListRoute> {
        // 화면정의서 03-01: [뒤로]는 홈
        BackHandler { navController.navigateToHome() }
        VisitListScreen(
            onAddSchedule = { navController.navigateOrReturn(VisitScheduleInputRoute()) },
            onEditSchedule = { visitId -> navController.navigateOrReturn(VisitScheduleInputRoute(editingVisitId = visitId)) },
            // 화면정의서 03-01: 다가오는 진료 버튼은 02-01 홈과 같고, 지난 진료의 요약 버튼은 03-09
            onVisitAction = { card, action ->
                when (action) {
                    VisitCardAction.WRITE_SUMMARY, VisitCardAction.VIEW_SUMMARY -> {
                        navController.navigateOrReturn(VisitSummaryRoute(card.id, fromPastVisit = card.isPast))
                    }

                    else -> {
                        navController.navigateOrReturn(CheatSheetRoute(card.id, action.opensCheatSheetWritingAhead))
                    }
                }
            },
            onBack = { navController.navigateToHome() },
            // High fi 03-01 머리글 오른쪽 ×, 진료 흐름을 닫고 홈
            onClose = { navController.navigateToHome() },
        )
    }
    composable<VisitScheduleInputRoute> { entry ->
        val route = entry.toRoute<VisitScheduleInputRoute>()
        VisitScheduleInputScreen(
            onCreated = { visitId, isToday ->
                if (route.fromVisitSelect) {
                    // 임시 - 화면정의서에 이 경로의 뒤로 규칙 나오면 교체
                    // 저장을 마친 03-02로 돌아가지 않도록 바꿔 끼워 03-05에서 뒤로 가면 03-04 진료 선택
                    // 화면정의서 03-04: 새로 저장한 진료가 오늘이면 진료 중 상태, 아니면 미리 적는 상태
                    navController.replace(entry, CheatSheetRoute(visitId, isWritingAhead = !isToday))
                } else {
                    // 완료 화면이 일정 입력을 바꿔 끼워, 뒤로 가면 일정 입력을 연 화면으로 이동
                    navController.replace(entry, VisitScheduleDoneRoute(visitId))
                }
            },
            // 03-01을 새로 열면 03-01의 [뒤로] 직후 들어온 경우 저장을 마친 화면이 아래에 남아, 닫고 들어온 화면으로 돌아감
            onUpdatedOrDeleted = { navController.leave(entry) },
            onBack = { navController.leave(entry) },
            editingVisitId = route.editingVisitId,
        )
    }
    composable<VisitScheduleDoneRoute> { entry ->
        val route = entry.toRoute<VisitScheduleDoneRoute>()
        VisitScheduleDoneScreen(
            visitId = route.visitId,
            onGoHome = { navController.navigateToHome() },
            onBack = { navController.leave(entry) },
        )
    }
    composable<VisitSelectRoute> { entry ->
        VisitSelectScreen(
            // 화면정의서 03-04: 오늘 진료는 진료 중 상태, 오늘이 아닌 진료는 미리 적는 상태
            onSelect = { visitId, isToday -> navController.navigateOrReturn(CheatSheetRoute(visitId, isWritingAhead = !isToday)) },
            onAddSchedule = { navController.navigateOrReturn(VisitScheduleInputRoute(fromVisitSelect = true)) },
            onBack = { navController.leave(entry) },
            // High fi 03-04 머리글 오른쪽 ×, 진료 흐름을 닫고 홈
            onClose = { navController.navigateToHome() },
        )
    }
    composable<CheatSheetRoute> { entry ->
        val route = entry.toRoute<CheatSheetRoute>()
        CheatSheetScreen(
            visitId = route.visitId,
            isWritingAhead = route.isWritingAhead,
            onVisitFinished = { navController.navigateOrReturn(VisitSummaryRoute(route.visitId)) },
            // 화면정의서 03-05: 미리 적는 상태의 [저장하기]는 홈
            onSaved = { navController.navigateToHome() },
            // 화면정의서 03-05: [×]는 진료 흐름을 닫고 홈, [뒤로]는 들어온 화면
            onClose = { navController.navigateToHome() },
            onBack = { navController.leave(entry) },
            // 화면정의서 03-06: 열람 동의 전 [공개 설정]은 05-03
            onOpenSharingSettings = { navController.navigateOrReturn(HealthCardSharingRoute) },
        )
    }
    composable<VisitSummaryRoute> { entry ->
        val route = entry.toRoute<VisitSummaryRoute>()
        VisitSummaryScreen(
            visitId = route.visitId,
            showsDelete = route.fromPastVisit,
            onSaved = { navController.navigateOrReturn(VisitDoneRoute) },
            // 일정 입력의 수정 · 삭제와 같게, 삭제를 마친 화면이 아래에 남지 않도록 닫고 들어온 화면으로 돌아감
            onDeleted = { navController.leave(entry) },
            onMissing = { navController.leaveMissingVisit(entry) },
            onRegisterMedication = { navController.navigateOrReturn(MedicationRegisterRoute) },
            // 화면정의서 03-09: [×]는 진료 흐름을 닫고 홈, [뒤로]는 들어온 화면
            onClose = { navController.navigateToHome() },
            onBack = { navController.leave(entry) },
        )
    }
    composable<VisitDoneRoute> {
        // 화면정의서 03-10: 뒤로 가면 03-09 진료 요약이 아닌 홈으로 이동
        VisitDoneScreen(onGoHome = { navController.navigateToHome() })
    }
}

/** 이미 삭제된 진료의 03-09를 닫음, 03-05에서 들어왔으면 같은 진료의 03-05까지 닫고 03-05를 연 화면으로 돌아감 */
private fun NavController.leaveMissingVisit(entry: NavBackStackEntry) {
    if (!isOnTop(entry)) return
    if (previousBackStackEntry?.destination?.hasRoute<CheatSheetRoute>() == true) {
        popBackStack(CheatSheetRoute::class, inclusive = true)
    } else {
        popBackStack()
    }
}
