package com.itdam.app.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.itdam.app.core.result.getOrNull
import com.itdam.app.domain.repository.VisitRepository
import com.itdam.app.feature.visit.VisitScheduleDoneScreen
import com.itdam.app.feature.visit.VisitScheduleInputScreen
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/** 03 진료 묶음의 화면 이동 */
internal fun NavGraphBuilder.visitGraph(navController: NavController) {
    composable<VisitListRoute> {
        val visitRepository: VisitRepository = koinInject()
        val scope = rememberCoroutineScope()
        // 화면정의서 03-01: [뒤로]는 홈
        BackHandler { navController.navigateToHome() }
        PlaceholderScreen(
            info = ScreenInfo.VISIT_LIST,
            actions =
                listOf(
                    PlaceholderAction(ADD_SCHEDULE, ScreenInfo.VISIT_SCHEDULE_INPUT) {
                        navController.navigateOrReturn(VisitScheduleInputRoute())
                    },
                    PlaceholderAction(UPCOMING_VISIT_BUTTON, ScreenInfo.CHEAT_SHEET) {
                        navController.navigateOrReturn(CheatSheetRoute)
                    },
                    // 임시 - 03-01 화면 구현되면 교체, 다가오는 진료 가운데 첫 일정의 수정 상태를 엶
                    PlaceholderAction(EDIT, ScreenInfo.VISIT_SCHEDULE_INPUT, CASE_EDIT_STATE) {
                        scope.launch {
                            val firstVisitId =
                                visitRepository
                                    .getUpcomingVisitCards()
                                    .getOrNull()
                                    ?.firstOrNull()
                                    ?.id
                            navController.navigateOrReturn(VisitScheduleInputRoute(editingVisitId = firstVisitId))
                        }
                    },
                    PlaceholderAction(VIEW_OR_WRITE_SUMMARY, ScreenInfo.VISIT_SUMMARY) {
                        navController.navigateOrReturn(VisitSummaryRoute)
                    },
                ),
        )
    }
    composable<VisitScheduleInputRoute> { entry ->
        val route = entry.toRoute<VisitScheduleInputRoute>()
        VisitScheduleInputScreen(
            onCreated = { visitId ->
                if (route.fromVisitSelect) {
                    // 임시 - 화면정의서에 이 경로의 뒤로 규칙 나오면 교체
                    // 저장을 마친 03-02로 돌아가지 않도록 바꿔 끼워 03-05에서 뒤로 가면 03-04 진료 선택
                    navController.replaceCurrent(CheatSheetRoute)
                } else {
                    // 완료 화면이 일정 입력을 바꿔 끼워, 뒤로 가면 일정 입력을 연 화면으로 이동
                    navController.replaceCurrent(VisitScheduleDoneRoute(visitId))
                }
            },
            onUpdatedOrDeleted = { navController.navigateOrReturn(VisitListRoute) },
            onBack = { navController.popBackStack() },
            editingVisitId = route.editingVisitId,
        )
    }
    composable<VisitScheduleDoneRoute> { entry ->
        val route = entry.toRoute<VisitScheduleDoneRoute>()
        VisitScheduleDoneScreen(
            visitId = route.visitId,
            onGoHome = { navController.navigateToHome() },
            onBack = { navController.popBackStack() },
        )
    }
    composable<VisitSelectRoute> {
        PlaceholderScreen(
            info = ScreenInfo.VISIT_SELECT,
            actions =
                listOf(
                    PlaceholderAction(VISIT_CARD, ScreenInfo.CHEAT_SHEET, CASE_VISIT_TODAY) {
                        navController.navigateOrReturn(CheatSheetRoute)
                    },
                    PlaceholderAction(VISIT_CARD, ScreenInfo.CHEAT_SHEET, CASE_VISIT_NOT_TODAY) {
                        navController.navigateOrReturn(CheatSheetRoute)
                    },
                    PlaceholderAction(ADD_IF_NOT_IN_LIST, ScreenInfo.VISIT_SCHEDULE_INPUT) {
                        navController.navigateOrReturn(VisitScheduleInputRoute(fromVisitSelect = true))
                    },
                    PlaceholderAction(ADD_SCHEDULE_WHEN_EMPTY, ScreenInfo.VISIT_SCHEDULE_INPUT, CASE_NO_UPCOMING_VISIT) {
                        navController.navigateOrReturn(VisitScheduleInputRoute(fromVisitSelect = true))
                    },
                ),
        )
    }
    composable<CheatSheetRoute> {
        PlaceholderScreen(
            info = ScreenInfo.CHEAT_SHEET,
            actions =
                listOf(
                    PlaceholderAction(QR_SHORTCUT, sheet = PlaceholderSheet(ScreenInfo.QR_SHORTCUT_SHEET)),
                    PlaceholderAction(VISIT_FINISHED, ScreenInfo.VISIT_SUMMARY) {
                        navController.navigateOrReturn(VisitSummaryRoute)
                    },
                    PlaceholderAction(SAVE_MEMO, ScreenInfo.HOME, CASE_WRITING_AHEAD) {
                        navController.navigateToHome()
                    },
                    PlaceholderAction(CLOSE_VISIT_FLOW, ScreenInfo.HOME) { navController.navigateToHome() },
                ),
        )
    }
    composable<VisitSummaryRoute> {
        PlaceholderScreen(
            info = ScreenInfo.VISIT_SUMMARY,
            actions =
                listOf(
                    PlaceholderAction(REGISTER_RECEIVED_MEDICATION, ScreenInfo.MEDICATION_REGISTER) {
                        navController.navigateOrReturn(MedicationRegisterRoute)
                    },
                    PlaceholderAction(SAVE, ScreenInfo.VISIT_DONE) { navController.navigateOrReturn(VisitDoneRoute) },
                    PlaceholderAction(DELETE_VISIT_RECORD, ScreenInfo.VISIT_LIST, CASE_FROM_PAST_VISIT) {
                        navController.navigateOrReturn(VisitListRoute)
                    },
                    PlaceholderAction(CLOSE_VISIT_FLOW, ScreenInfo.HOME) { navController.navigateToHome() },
                ),
        )
    }
    composable<VisitDoneRoute> {
        // 화면정의서 03-10: 뒤로 가면 03-09 진료 요약이 아닌 홈으로 이동
        BackHandler { navController.navigateToHome() }
        PlaceholderScreen(
            info = ScreenInfo.VISIT_DONE,
            actions =
                listOf(
                    PlaceholderAction(GO_HOME, ScreenInfo.HOME) { navController.navigateToHome() },
                ),
        )
    }
}

/** 03-03 진료 확인 팝업, 오늘 진료가 있을 때 05-01 건강 카드의 "현재 진료중이신가요?"로 열림 */
internal fun visitConfirmDialog(navController: NavController): PlaceholderSheet =
    PlaceholderSheet(
        info = ScreenInfo.VISIT_CONFIRM_DIALOG,
        actions =
            listOf(
                PlaceholderAction(NOT_THIS_VISIT, ScreenInfo.VISIT_SELECT) {
                    navController.navigateOrReturn(VisitSelectRoute)
                },
                PlaceholderAction(CORRECT, ScreenInfo.CHEAT_SHEET) { navController.navigateOrReturn(CheatSheetRoute) },
            ),
        isDialog = true,
    )

private const val ADD_SCHEDULE = "일정 추가"
private const val UPCOMING_VISIT_BUTTON = "다가오는 진료 카드 버튼"
private const val EDIT = "수정"
private const val VIEW_OR_WRITE_SUMMARY = "요약 보기 · 요약 작성"
private const val QR_SHORTCUT = "QR 바로가기"
private const val VISIT_FINISHED = "진료 끝났어요 →"
private const val SAVE_MEMO = "저장하기"
private const val REGISTER_RECEIVED_MEDICATION = "받은 약봉투 등록하기"
private const val SAVE = "저장"
private const val DELETE_VISIT_RECORD = "이 진료 기록 삭제"
private const val GO_HOME = "홈으로"
private const val CLOSE_VISIT_FLOW = "×"
private const val NOT_THIS_VISIT = "이 진료가 아니에요"
private const val CORRECT = "맞아요"
private const val VISIT_CARD = "진료 카드"
private const val ADD_IF_NOT_IN_LIST = "목록에 없다면 진료 일정을 추가해보세요"
private const val ADD_SCHEDULE_WHEN_EMPTY = "진료 일정을 추가해보세요"

private const val CASE_EDIT_STATE = "수정 상태"
private const val CASE_FROM_PAST_VISIT = "진료 전체보기의 지난 진료에서 들어왔을 때"
private const val CASE_WRITING_AHEAD = "미리 적을 때"
private const val CASE_VISIT_TODAY = "오늘 진료 · 진료 중 상태로 열림"
private const val CASE_VISIT_NOT_TODAY = "오늘이 아닌 진료 · 미리 적는 상태로 열림"
private const val CASE_NO_UPCOMING_VISIT = "예정된 진료가 없을 때"
