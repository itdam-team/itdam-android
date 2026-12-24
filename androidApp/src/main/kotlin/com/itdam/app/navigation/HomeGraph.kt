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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.itdam.app.R
import com.itdam.app.designsystem.component.rememberDragSheetState
import com.itdam.app.feature.healthcard.HealthCardSheet
import com.itdam.app.feature.healthcard.HealthCardViewModel
import com.itdam.app.feature.home.HomeScreen
import com.itdam.app.feature.home.HomeViewModel
import com.itdam.app.feature.visit.QrShortcutViewModel
import com.itdam.app.feature.visit.VisitConfirmDialog
import kotlinx.coroutines.flow.map
import org.koin.compose.viewmodel.koinViewModel

/**
 * 02 홈 묶음의 화면 이동, 홈 아래에는 건강 카드 바와 [+]
 * 02-02 추가 메뉴와 05-01 건강 카드 시트는 홈 위에 겹치는 상태이고 뒤로 가기는 [HomeOverlayState.back] 순서를 따름
 */
@OptIn(ExperimentalMaterial3Api::class)
internal fun NavGraphBuilder.homeGraph(navController: NavController) {
    composable<HomeRoute> { entry ->
        // 시스템이 앱을 종료했다가 되살릴 때도 펼친 시트를 그대로 둠
        var overlay by rememberSaveable(stateSaver = HomeOverlayStateSaver) { mutableStateOf(HomeOverlayState()) }
        val arrival by entry.savedStateHandle.getStateFlow<Boolean?>(HOME_ARRIVAL_KEY, null).collectAsState()
        val sheetState =
            rememberDragSheetState(
                startsExpanded = overlay.isHealthCardExpanded,
                onCollapsed = { overlay = overlay.collapseHealthCard() },
            )
        // 홈을 떠날 때 시트를 숨겨 두므로 첫 화면은 언제나 접힌 시트, 여기서 펼칠지 정함
        LaunchedEffect(arrival) {
            val healthCardExpanded = arrival
            if (healthCardExpanded == null) {
                overlay = overlay.returnFromOtherScreen()
                if (overlay.isHealthCardExpanded) sheetState.expand()
                return@LaunchedEffect
            }
            overlay = overlay.arriveFromOtherScreen()
            if (healthCardExpanded) {
                overlay = overlay.expandHealthCard()
                sheetState.expand()
            } else {
                sheetState.snapToCollapsed()
            }
            entry.savedStateHandle[HOME_ARRIVAL_KEY] = null
        }
        // 펼칠 때마다 새로 불러와, 이 시트에서 간 화면에서 고친 내용을 돌아왔을 때 반영
        val healthCardViewModel = koinViewModel<HealthCardViewModel>()
        val qrViewModel = koinViewModel<QrShortcutViewModel>()
        LaunchedEffect(overlay.isHealthCardExpanded) {
            if (overlay.isHealthCardExpanded) {
                healthCardViewModel.load()
            } else {
                healthCardViewModel.collapseSections()
                qrViewModel.close()
            }
        }
        // 새로 발급하면 앞 링크가 폐기되므로 완전히 펼친 뒤에만 발급
        // 살짝 내렸다 다시 펼치거나 화면을 돌려 다시 그려질 때는 받은 QR을 그대로 씀
        LaunchedEffect(sheetState.isExpanded) {
            if (sheetState.isExpanded && !qrViewModel.uiState.value.isOpen) qrViewModel.open()
        }
        BackHandler(enabled = overlay.handlesBack) {
            val next = overlay.back()
            // 시트를 닫을 차례면 내려가는 모습을 보여 주고, 완전히 접힌 뒤 상태를 바꿈
            if (overlay.isHealthCardExpanded && !next.isHealthCardExpanded) sheetState.collapse() else overlay = next
        }
        // 다른 화면으로 가면 시트를 바로 숨기고, 돌아왔을 때 접힌 자리에서 다시 올라오게 함
        val leaveSheet: () -> Unit = {
            overlay = overlay.leaveFromHealthCard()
            sheetState.snapToCollapsed()
        }
        val homeViewModel = koinViewModel<HomeViewModel>()
        val userName by remember(homeViewModel) { homeViewModel.uiState.map { it.userName } }.collectAsState(initial = null)

        HomeScreen(
            viewModel = homeViewModel,
            // 시트가 올라와 있는 동안 화면 읽기가 뒤의 홈을 읽지 않게 함
            modifier = if (overlay.isHealthCardExpanded) Modifier.clearAndSetSemantics {} else Modifier,
            onOpenMore = { navController.navigateOrReturn(MoreRoute) },
            onOpenNotifications = { navController.navigateOrReturn(NotificationsRoute) },
            onOpenVisitList = { navController.navigateOrReturn(VisitListRoute) },
            onOpenCheatSheet = { visitId, isWritingAhead -> navController.navigateOrReturn(CheatSheetRoute(visitId, isWritingAhead)) },
            onOpenVisitSummary = { visitId -> navController.navigateOrReturn(VisitSummaryRoute(visitId)) },
            onAddVisitSchedule = { navController.navigateOrReturn(VisitScheduleInputRoute()) },
            onOpenMedicationList = { navController.navigateToMedicationSchedule(MedicationListRoute) },
            // 화면정의서에 [약 등록]의 이동이 없어 다른 약 추가 버튼과 같은 04-04로 보냄
            onRegisterMedication = { navController.navigateOrReturn(MedicationRegisterRoute) },
            bottomBar = { barUserName ->
                HomeBottomBar(
                    userName = barUserName,
                    isAddButtonVisible = overlay.isAddButtonVisible,
                    isAddMenuOpen = overlay.isAddMenuOpen,
                    onAddClick = { overlay = overlay.openAddMenu() },
                    onCloseAddMenu = { overlay = overlay.closeAddMenu() },
                    // 화면정의서 02-02: 메뉴가 열린 동안 바깥(건강 카드 바 포함)을 누르면 메뉴만 닫힘
                    onOpenHealthCard = {
                        if (overlay.isAddMenuOpen) {
                            overlay = overlay.closeAddMenu()
                        } else {
                            overlay = overlay.expandHealthCard()
                            sheetState.expand()
                        }
                    },
                    healthCardDrag =
                        HealthCardBarDrag(
                            onBarMeasured = { sheetState.collapsedHeight = it },
                            onDrag = { delta ->
                                // 위로 끌기 시작할 때 시트를 띄우고, 메뉴가 열린 동안은 띄우지 않음
                                if (delta < 0f) overlay = overlay.expandHealthCard()
                                if (overlay.isHealthCardExpanded) sheetState.dragBy(delta)
                            },
                            onDragStopped = { velocity ->
                                if (overlay.isAddMenuOpen) overlay = overlay.closeAddMenu()
                                if (overlay.isHealthCardExpanded) sheetState.settle(velocity)
                            },
                        ),
                    addMenuItems =
                        addMenuItems(navController).map { item ->
                            AddMenuItem(item.text, item.iconRes) {
                                overlay = overlay.closeAddMenu()
                                item.onClick()
                            }
                        },
                )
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
            HealthCardSheet(
                sheetState = sheetState,
                userName = userName,
                viewModel = healthCardViewModel,
                qrViewModel = qrViewModel,
                onEdit = {
                    leaveSheet()
                    navController.navigateToQuestionnaireChecklist()
                },
                onOpenSharingSettings = {
                    leaveSheet()
                    navController.navigateOrReturn(HealthCardSharingRoute)
                },
                onContinueQuestionnaire = { item ->
                    leaveSheet()
                    navController.navigateOrReturn(questionnaireItemRoute(item, editing = false))
                },
                onAskInVisit = { overlay = overlay.openPopupOnSheet() },
                isAskingVisit = overlay.isPopupOnSheetOpen,
            )
        }
        // 화면정의서 05-01: 03-03 진료 확인 팝업은 시트 위에 겹쳐 뜨고, 물어볼 오늘 진료가 없으면 띄우지 않고 03-04
        if (overlay.isPopupOnSheetOpen) {
            VisitConfirmDialog(
                onConfirm = { visitId ->
                    leaveSheet()
                    navController.navigateOrReturn(CheatSheetRoute(visitId, isWritingAhead = false))
                },
                onSelectOther = {
                    leaveSheet()
                    navController.navigateOrReturn(VisitSelectRoute)
                },
                onDismiss = { overlay = overlay.closePopupOnSheet() },
            )
        }
    }
}

/** 02-02 추가 메뉴의 두 버튼, 홈의 건강 카드 바 위 [+]로 열림 */
private fun addMenuItems(navController: NavController): List<AddMenuItem> =
    listOf(
        AddMenuItem(REGISTER_SCHEDULE, R.drawable.ic_calendar_menu) {
            navController.navigateOrReturn(VisitScheduleInputRoute())
        },
        AddMenuItem(ADD_MEDICATION, R.drawable.ic_pill_menu) {
            navController.navigateOrReturn(MedicationRegisterRoute)
        },
    )

private val HomeOverlayStateSaver =
    listSaver<HomeOverlayState, Boolean>(
        save = { listOf(it.isAddMenuOpen, it.isHealthCardExpanded, it.isPopupOnSheetOpen, it.expandsHealthCardOnReturn) },
        restore = { (isAddMenuOpen, isHealthCardExpanded, isPopupOnSheetOpen, expandsHealthCardOnReturn) ->
            HomeOverlayState(isAddMenuOpen, isHealthCardExpanded, isPopupOnSheetOpen, expandsHealthCardOnReturn)
        },
    )

// 추가 메뉴의 두 버튼이 너비를 똑같이 나눠 가짐
private const val REGISTER_SCHEDULE = "일정 등록"
private const val ADD_MEDICATION = "먹는 약 추가"
