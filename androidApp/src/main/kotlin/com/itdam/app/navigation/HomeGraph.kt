package com.itdam.app.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

/** 02 홈 묶음의 화면 이동. 홈은 하단 바가 보이는 탭의 첫 화면이다. */
internal fun NavGraphBuilder.homeGraph(navController: NavController) {
    composable<HomeRoute> {
        PlaceholderScreen(
            info = ScreenInfo.HOME,
            actions = listOf(
                PlaceholderAction(MENU, ScreenInfo.MORE) { navController.navigateOrReturn(MoreRoute) },
                PlaceholderAction(BELL, ScreenInfo.NOTIFICATIONS) { navController.navigateOrReturn(NotificationsRoute) },
                PlaceholderAction(VIEW_ALL_SCHEDULES, ScreenInfo.VISIT_LIST) {
                    navController.navigateOrReturn(VisitListRoute)
                },
                PlaceholderAction(WRITE_VISIT_MEMO, ScreenInfo.CHEAT_SHEET) {
                    navController.navigateOrReturn(CheatSheetRoute)
                },
                PlaceholderAction(ADD_MEMO, ScreenInfo.CHEAT_SHEET) { navController.navigateOrReturn(CheatSheetRoute) },
                PlaceholderAction(START_VISIT, ScreenInfo.CHEAT_SHEET) {
                    navController.navigateOrReturn(CheatSheetRoute)
                },
                PlaceholderAction(WRITE_VISIT_SUMMARY, ScreenInfo.VISIT_SUMMARY) {
                    navController.navigateOrReturn(VisitSummaryRoute)
                },
                PlaceholderAction(ADD_VISIT_SCHEDULE, ScreenInfo.VISIT_SCHEDULE_INPUT, CASE_NO_UPCOMING_VISIT) {
                    navController.navigateOrReturn(VisitScheduleInputRoute)
                },
                PlaceholderAction(VIEW_ALL_MEDICATIONS, ScreenInfo.MEDICATION_LIST) {
                    navController.navigateOrReturn(MedicationListRoute)
                },
            ) + medicationCheckActions(),
            bottomBar = mainTabBottomBar(ScreenInfo.HOME, navController),
        )
    }
}

/** 시간대별 체크와 묶음별 체크. 필요할 때 먹는 약이 들어 있으면 02-03 확인 팝업을 띄운다. 02-01 홈과 04-01이 같다. */
internal fun medicationCheckActions(): List<PlaceholderAction> =
    listOf(
        PlaceholderAction(CHECK_BY_TIME, case = CASE_HAS_AS_NEEDED, sheet = asNeededMedicationDialog()),
        PlaceholderAction(CHECK_BY_GROUP, case = CASE_HAS_AS_NEEDED, sheet = asNeededMedicationDialog()),
    )

/** 02-02 추가 시트. 홈과 건강 카드의 하단 [+]로 연다. */
internal fun addSheet(navController: NavController): PlaceholderSheet =
    PlaceholderSheet(
        info = ScreenInfo.ADD_SHEET,
        actions = listOf(
            PlaceholderAction(ADD_VISIT_SCHEDULE_IN_SHEET, ScreenInfo.VISIT_SCHEDULE_INPUT) {
                navController.navigateOrReturn(VisitScheduleInputRoute)
            },
            PlaceholderAction(REGISTER_MEDICATION, ScreenInfo.MEDICATION_REGISTER) {
                navController.navigateOrReturn(MedicationRegisterRoute)
            },
        ),
    )

/** 02-03 필요할 때 먹는 약 확인 팝업. 화면정의서에 다른 화면으로 가는 버튼이 없어 닫기만 둔다. */
private fun asNeededMedicationDialog(): PlaceholderSheet =
    PlaceholderSheet(ScreenInfo.AS_NEEDED_MEDICATION_DIALOG, isDialog = true)

/** 02-01 홈과 05-01 건강 카드의 하단 바. 탭을 오가고 [+]로 02-02 추가 시트를 연다. */
internal fun mainTabBottomBar(
    selectedTab: ScreenInfo,
    navController: NavController,
): @Composable ((PlaceholderSheet) -> Unit) -> Unit = { openSheet ->
    ItdamBottomBar(
        selectedTab = selectedTab,
        onHomeClick = { navController.navigateToHome() },
        onAddClick = { openSheet(addSheet(navController)) },
        onHealthCardClick = { navController.navigateOrReturn(HealthCardRoute) },
    )
}

private const val MENU = "≡"
private const val BELL = "종"
private const val VIEW_ALL_SCHEDULES = "전체 일정 보기"
private const val WRITE_VISIT_MEMO = "진료 준비 메모 작성"
private const val ADD_MEMO = "메모 추가"
private const val START_VISIT = "진료 시작"
private const val WRITE_VISIT_SUMMARY = "진료 요약 작성"
private const val ADD_VISIT_SCHEDULE = "진료 일정 추가하기"
private const val VIEW_ALL_MEDICATIONS = "먹는 약 전체 보기"
private const val CHECK_BY_TIME = "시간대별 체크"
private const val CHECK_BY_GROUP = "약 묶음 별 체크"
private const val ADD_VISIT_SCHEDULE_IN_SHEET = "진료 일정 추가"
private const val REGISTER_MEDICATION = "약 등록"

private const val CASE_NO_UPCOMING_VISIT = "예정된 진료가 없을 때"
private const val CASE_HAS_AS_NEEDED = "필요할 때 먹는 약이 들어 있을 때"
