package com.itdam.app.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

/**
 * 02 홈 묶음의 화면 이동, 홈 아래에는 건강 카드 바와 [+]
 * 05-01 건강 카드는 홈 위에 펼쳐지는 시트이고 뒤로 가기는 [HomeOverlayState.back] 순서를 따름
 */
internal fun NavGraphBuilder.homeGraph(navController: NavController) {
    composable<HomeRoute> { entry ->
        // 시스템이 앱을 종료했다가 되살릴 때도 펼친 시트를 그대로 둠 (2026-12-12 사용자 결정)
        var overlay by rememberSaveable(stateSaver = HomeOverlayStateSaver) { mutableStateOf(HomeOverlayState()) }
        val arrival by entry.savedStateHandle.getStateFlow<Boolean?>(HOME_ARRIVAL_KEY, null).collectAsState()
        LaunchedEffect(arrival) {
            val healthCardExpanded = arrival ?: return@LaunchedEffect
            overlay = overlay.arriveFromOtherScreen()
            if (healthCardExpanded) overlay = overlay.expandHealthCard()
            entry.savedStateHandle[HOME_ARRIVAL_KEY] = null
        }
        BackHandler(enabled = overlay.handlesBack) { overlay = overlay.back() }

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
            bottomBar = { openSheet ->
                HomeBottomBar(
                    isAddButtonVisible = overlay.isAddButtonVisible,
                    onAddClick = { openSheet(addSheet(navController)) },
                    onOpenHealthCard = { overlay = overlay.expandHealthCard() },
                )
            },
        )

        if (overlay.isHealthCardExpanded) {
            HealthCardSheet(onCollapsed = { overlay = overlay.collapseHealthCard() }) {
                PlaceholderBody(
                    info = ScreenInfo.HEALTH_CARD,
                    actions = healthCardActions(navController),
                    onAction = { action ->
                        // 시트 안에서 여는 팝업은 03-03 진료 확인 팝업 하나
                        if (action.sheet == null) action.onClick() else overlay = overlay.openPopupOnSheet()
                    },
                )
            }
        }
        if (overlay.isPopupOnSheetOpen) {
            PlaceholderSheetHost(
                sheet = visitConfirmDialog(navController),
                onAction = { action ->
                    overlay = overlay.closePopupOnSheet()
                    action.onClick()
                },
                onDismiss = { overlay = overlay.closePopupOnSheet() },
            )
        }
    }
}

/** 시간대별 체크와 묶음별 체크, 필요할 때 먹는 약이 있으면 02-03 확인 팝업 표시 (02-01 홈과 04-01 공통) */
internal fun medicationCheckActions(): List<PlaceholderAction> =
    listOf(
        PlaceholderAction(CHECK_BY_TIME, case = CASE_HAS_AS_NEEDED, sheet = asNeededMedicationDialog()),
        PlaceholderAction(CHECK_BY_GROUP, case = CASE_HAS_AS_NEEDED, sheet = asNeededMedicationDialog()),
    )

/** 02-02 추가 시트, 홈의 건강 카드 바 위 [+]로 열림 */
private fun addSheet(navController: NavController): PlaceholderSheet =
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

/** 02-03 필요할 때 먹는 약 확인 팝업, 화면정의서에 다른 화면으로 가는 버튼이 없어 닫기만 표시 */
private fun asNeededMedicationDialog(): PlaceholderSheet =
    PlaceholderSheet(ScreenInfo.AS_NEEDED_MEDICATION_DIALOG, isDialog = true)

private val HomeOverlayStateSaver = listSaver<HomeOverlayState, Boolean>(
    save = { listOf(it.isAddMenuOpen, it.isHealthCardExpanded, it.isPopupOnSheetOpen) },
    restore = { (isAddMenuOpen, isHealthCardExpanded, isPopupOnSheetOpen) ->
        HomeOverlayState(isAddMenuOpen, isHealthCardExpanded, isPopupOnSheetOpen)
    },
)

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
