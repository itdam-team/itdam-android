package com.itdam.app.navigation

import androidx.activity.compose.BackHandler
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

/** 03 진료 묶음의 화면 이동 */
internal fun NavGraphBuilder.visitGraph(navController: NavController) {
    composable<VisitListRoute> {
        // 화면정의서 03-01: [뒤로]는 홈
        BackHandler { navController.navigateToHome() }
        PlaceholderScreen(
            info = ScreenInfo.VISIT_LIST,
            actions =
                listOf(
                    PlaceholderAction(ADD_SCHEDULE, ScreenInfo.VISIT_SCHEDULE_INPUT) {
                        navController.navigateOrReturn(VisitScheduleInputRoute)
                    },
                    PlaceholderAction(UPCOMING_VISIT_BUTTON, ScreenInfo.CHEAT_SHEET) {
                        navController.navigateOrReturn(CheatSheetRoute)
                    },
                    PlaceholderAction(EDIT, ScreenInfo.VISIT_SCHEDULE_INPUT, CASE_EDIT_STATE) {
                        navController.navigateOrReturn(VisitScheduleInputRoute)
                    },
                    PlaceholderAction(VIEW_OR_WRITE_SUMMARY, ScreenInfo.VISIT_SUMMARY) {
                        navController.navigateOrReturn(VisitSummaryRoute)
                    },
                ),
        )
    }
    composable<VisitScheduleInputRoute> {
        PlaceholderScreen(
            info = ScreenInfo.VISIT_SCHEDULE_INPUT,
            actions =
                listOf(
                    PlaceholderAction(SAVE_SCHEDULE, ScreenInfo.HOME, CASE_NEW_SCHEDULE) {
                        navController.navigateToHome()
                    },
                    PlaceholderAction(SAVE_OR_DELETE_SCHEDULE, ScreenInfo.VISIT_LIST, CASE_EDIT_STATE) {
                        navController.navigateOrReturn(VisitListRoute)
                    },
                    // 임시 - 화면정의서에 이 경로의 뒤로 규칙 나오면 교체, 2026-12-13 사용자 결정
                    // 저장을 마친 03-02로 돌아가지 않도록 바꿔 끼워 03-05에서 뒤로 가면 03-04 진료 선택
                    PlaceholderAction(SAVE_SCHEDULE, ScreenInfo.CHEAT_SHEET, CASE_FROM_VISIT_SELECT_TODAY) {
                        navController.replaceCurrent(CheatSheetRoute)
                    },
                    PlaceholderAction(SAVE_SCHEDULE, ScreenInfo.CHEAT_SHEET, CASE_FROM_VISIT_SELECT_NOT_TODAY) {
                        navController.replaceCurrent(CheatSheetRoute)
                    },
                ),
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
                        navController.navigateOrReturn(VisitScheduleInputRoute)
                    },
                    PlaceholderAction(ADD_SCHEDULE_WHEN_EMPTY, ScreenInfo.VISIT_SCHEDULE_INPUT, CASE_NO_UPCOMING_VISIT) {
                        navController.navigateOrReturn(VisitScheduleInputRoute)
                    },
                ),
        )
    }
    composable<CheatSheetRoute> {
        PlaceholderScreen(
            info = ScreenInfo.CHEAT_SHEET,
            actions =
                measurementActions() +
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
                measurementActions() +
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

/** 03-05 커닝페이퍼와 03-09 진료 요약의 수치 칸, 진료로 가는 병에 따라 혈압이나 혈당 시트를 열고 저장하면 닫힘 */
private fun measurementActions(): List<PlaceholderAction> =
    listOf(
        PlaceholderAction(
            MEASUREMENT_FIELD,
            case = CASE_HYPERTENSION,
            sheet = PlaceholderSheet(ScreenInfo.BLOOD_PRESSURE_SHEET),
        ),
        PlaceholderAction(
            MEASUREMENT_FIELD,
            case = CASE_DIABETES,
            sheet = PlaceholderSheet(ScreenInfo.BLOOD_SUGAR_SHEET),
        ),
    )

private const val ADD_SCHEDULE = "일정 추가"
private const val UPCOMING_VISIT_BUTTON = "다가오는 진료 카드 버튼"
private const val EDIT = "수정"
private const val VIEW_OR_WRITE_SUMMARY = "요약 보기 · 요약 작성"
private const val SAVE_SCHEDULE = "일정 저장"
private const val SAVE_OR_DELETE_SCHEDULE = "일정 저장 · 일정 삭제"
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
private const val MEASUREMENT_FIELD = "수치 칸"

private const val CASE_EDIT_STATE = "수정 상태"
private const val CASE_NEW_SCHEDULE = "새 일정"
private const val CASE_FROM_VISIT_SELECT_TODAY = "진료 선택에서 들어왔고 날짜가 오늘일 때 · 진료 중 상태로 열림"
private const val CASE_FROM_VISIT_SELECT_NOT_TODAY = "진료 선택에서 들어왔고 날짜가 오늘이 아닐 때 · 미리 적는 상태로 열림"
private const val CASE_FROM_PAST_VISIT = "진료 전체보기의 지난 진료에서 들어왔을 때"
private const val CASE_WRITING_AHEAD = "미리 적을 때"
private const val CASE_VISIT_TODAY = "오늘 진료 · 진료 중 상태로 열림"
private const val CASE_VISIT_NOT_TODAY = "오늘이 아닌 진료 · 미리 적는 상태로 열림"
private const val CASE_NO_UPCOMING_VISIT = "예정된 진료가 없을 때"
private const val CASE_HYPERTENSION = "고혈압으로 가는 진료"
private const val CASE_DIABETES = "당뇨병으로 가는 진료"
