package com.itdam.app.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

/**
 * 02 홈 묶음의 화면 이동, 홈 아래에는 건강 카드 바와 [+]
 * 02-02 추가 메뉴와 05-01 건강 카드 시트는 홈 위에 겹치는 상태이고 뒤로 가기는 [HomeOverlayState.back] 순서를 따름
 */
@OptIn(ExperimentalMaterial3Api::class)
internal fun NavGraphBuilder.homeGraph(navController: NavController) {
    composable<HomeRoute> { entry ->
        // 시스템이 앱을 종료했다가 되살릴 때도 펼친 시트를 그대로 둠 (2026-12-12 사용자 결정)
        var overlay by rememberSaveable(stateSaver = HomeOverlayStateSaver) { mutableStateOf(HomeOverlayState()) }
        val arrival by entry.savedStateHandle.getStateFlow<Boolean?>(HOME_ARRIVAL_KEY, null).collectAsState()
        // 홈을 떠날 때 시트를 숨겨 두므로 첫 화면은 언제나 접힌 시트, 여기서 펼칠지 정함
        LaunchedEffect(arrival) {
            val healthCardExpanded = arrival
            if (healthCardExpanded == null) {
                overlay = overlay.returnFromOtherScreen()
                return@LaunchedEffect
            }
            overlay = overlay.arriveFromOtherScreen()
            if (healthCardExpanded) overlay = overlay.expandHealthCard()
            entry.savedStateHandle[HOME_ARRIVAL_KEY] = null
        }
        BackHandler(enabled = overlay.handlesBack) { overlay = overlay.back() }
        val sheetActions = healthCardActions(navController)
        // 시트 위 팝업을 연 버튼의 자리, 앱이 종료됐다 되살아나도 같은 팝업을 띄우도록 저장
        var popupActionIndex by rememberSaveable { mutableIntStateOf(NO_POPUP_ACTION) }

        PlaceholderScreen(
            info = ScreenInfo.HOME,
            actions =
                listOf(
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
            bottomBar = {
                HomeBottomBar(
                    isAddButtonVisible = overlay.isAddButtonVisible,
                    isAddMenuOpen = overlay.isAddMenuOpen,
                    onAddClick = { overlay = overlay.openAddMenu() },
                    onCloseAddMenu = { overlay = overlay.closeAddMenu() },
                    // 화면정의서 02-02: 메뉴가 열린 동안 바깥(건강 카드 바 포함)을 누르면 메뉴만 닫힘
                    onOpenHealthCard = {
                        overlay = if (overlay.isAddMenuOpen) overlay.closeAddMenu() else overlay.expandHealthCard()
                    },
                ) {
                    addMenuActions(navController).forEach { action ->
                        PlaceholderActionButton(
                            action = action,
                            onClick = {
                                overlay = overlay.closeAddMenu()
                                action.onClick()
                            },
                            modifier = Modifier.weight(MENU_BUTTON_WEIGHT),
                        )
                    }
                }
            },
            contentOverlay = {
                // 화면정의서 02-02: 메뉴가 열린 동안 뒤 화면을 어둡게 가리고, 바깥을 누르면 닫힘
                if (overlay.isAddMenuOpen) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .background(BottomSheetDefaults.ScrimColor)
                                .clickable { overlay = overlay.closeAddMenu() },
                    )
                }
            },
        )

        if (overlay.isHealthCardExpanded) {
            HealthCardSheet(onCollapsed = { overlay = overlay.collapseHealthCard() }) {
                PlaceholderBody(
                    info = ScreenInfo.HEALTH_CARD,
                    actions = sheetActions,
                    onAction = { action ->
                        if (action.sheet == null) {
                            overlay = overlay.leaveFromHealthCard()
                            action.onClick()
                        } else {
                            popupActionIndex = sheetActions.indexOf(action)
                            overlay = overlay.openPopupOnSheet()
                        }
                    },
                )
            }
        }
        // 화면정의서 05-01: 시트 위에 겹쳐 뜨는 팝업은 누른 버튼에 달린 것 (03-03 진료 확인 팝업, QR 크게 보기)
        val popupOnSheet = sheetActions.getOrNull(popupActionIndex)?.sheet
        if (overlay.isPopupOnSheetOpen && popupOnSheet != null) {
            PlaceholderSheetHost(
                sheet = popupOnSheet,
                onAction = { action ->
                    overlay = overlay.leaveFromHealthCard()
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

/** 02-02 추가 메뉴의 두 버튼, 홈의 건강 카드 바 위 [+]로 열림 */
private fun addMenuActions(navController: NavController): List<PlaceholderAction> =
    listOf(
        PlaceholderAction(REGISTER_SCHEDULE, ScreenInfo.VISIT_SCHEDULE_INPUT) {
            navController.navigateOrReturn(VisitScheduleInputRoute)
        },
        PlaceholderAction(ADD_MEDICATION, ScreenInfo.MEDICATION_REGISTER) {
            navController.navigateOrReturn(MedicationRegisterRoute)
        },
    )

/** 02-03 필요할 때 먹는 약 확인 팝업, 화면정의서에 다른 화면으로 가는 버튼이 없어 닫기만 표시 */
private fun asNeededMedicationDialog(): PlaceholderSheet = PlaceholderSheet(ScreenInfo.AS_NEEDED_MEDICATION_DIALOG, isDialog = true)

private val HomeOverlayStateSaver =
    listSaver<HomeOverlayState, Boolean>(
        save = { listOf(it.isAddMenuOpen, it.isHealthCardExpanded, it.isPopupOnSheetOpen, it.expandsHealthCardOnReturn) },
        restore = { (isAddMenuOpen, isHealthCardExpanded, isPopupOnSheetOpen, expandsHealthCardOnReturn) ->
            HomeOverlayState(isAddMenuOpen, isHealthCardExpanded, isPopupOnSheetOpen, expandsHealthCardOnReturn)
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

// 시트 위 팝업을 연 버튼이 없음
private const val NO_POPUP_ACTION = -1

// 추가 메뉴의 두 버튼이 너비를 똑같이 나눠 가짐
private const val MENU_BUTTON_WEIGHT = 1f
private const val REGISTER_SCHEDULE = "일정 등록"
private const val ADD_MEDICATION = "먹는 약 추가"

private const val CASE_NO_UPCOMING_VISIT = "예정된 진료가 없을 때"
private const val CASE_HAS_AS_NEEDED = "필요할 때 먹는 약이 들어 있을 때"
