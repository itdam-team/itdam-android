package com.itdam.app.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.itdam.app.feature.medication.MedicationConfirmScreen
import com.itdam.app.feature.medication.MedicationRecordScreen
import com.itdam.app.feature.medication.MedicationRegisterDoneScreen
import com.itdam.app.feature.medication.MedicationRegisterScreen

/** 04 복약 · 약 등록 묶음의 화면 이동, 04-01과 04-02는 한 페이지 안의 두 탭이라 상태를 남긴 채 서로 바꿔 끼움 */
internal fun NavGraphBuilder.medicationGraph(navController: NavController) {
    composable<MedicationRecordRoute> {
        MedicationRecordScreen(
            onBack = { navController.popBackStack() },
            onOpenMedicationList = { navController.switchMedicationTab(MedicationListRoute) },
            onRegisterMedication = { navController.navigateOrReturn(MedicationRegisterRoute) },
        )
    }
    composable<MedicationListRoute> {
        PlaceholderScreen(
            info = ScreenInfo.MEDICATION_LIST,
            actions =
                listOf(
                    PlaceholderAction(MEDICATION_RECORD_TAB, ScreenInfo.MEDICATION_RECORD) {
                        navController.switchMedicationTab(MedicationRecordRoute)
                    },
                    PlaceholderAction(EDIT, sheet = medicationEditSheet()),
                    PlaceholderAction(ADD_MEDICATION, ScreenInfo.MEDICATION_REGISTER) {
                        navController.navigateOrReturn(MedicationRegisterRoute)
                    },
                ),
        )
    }
    composable<MedicationRegisterRoute> { entry ->
        val savedBundleId by entry.savedStateHandle.getStateFlow<String?>(SAVED_BUNDLE_ID_KEY, null).collectAsState()
        MedicationRegisterScreen(
            savedBundleId = savedBundleId,
            onSavedBundleHandled = { entry.savedStateHandle[SAVED_BUNDLE_ID_KEY] = null },
            onEnterDirectly = { bundleName -> navController.navigateOrReturn(MedicationConfirmRoute(bundleName)) },
            onNext = { navController.finishMedicationRegister() },
            onBack = { navController.popBackStack() },
        )
    }
    composable<MedicationConfirmRoute> { entry ->
        MedicationConfirmScreen(
            bundleName = entry.toRoute<MedicationConfirmRoute>().bundleName,
            // 저장한 묶음의 id를 04-04에 남기고 돌아가 약봉투 카드로 쌓음
            onSaved = { bundleId ->
                navController.previousBackStackEntry?.savedStateHandle?.set(SAVED_BUNDLE_ID_KEY, bundleId)
                navController.popBackStack()
            },
            onBack = { navController.popBackStack() },
        )
    }
    composable<MedicationRegisterDoneRoute> { entry ->
        val returnsHome = entry.toRoute<MedicationRegisterDoneRoute>().returnsHome
        val finish: () -> Unit = { if (returnsHome) navController.navigateToHome() else navController.popBackStack() }
        BackHandler(onBack = finish)
        MedicationRegisterDoneScreen(returnsHome = returnsHome, onFinish = finish)
    }
}

/**
 * 04-04 [다음으로], 04-07 등록 완료가 04-04를 바꿔 끼워 뒤로 가면 약 등록을 연 화면
 * 01-12 문진에서 들어온 등록은 04-07 없이 01-12로 돌아감
 */
private fun NavController.finishMedicationRegister() {
    val opener = previousBackStackEntry?.destination
    if (opener?.hasRoute<CurrentMedicationRoute>() == true) {
        popBackStack()
    } else {
        replaceCurrent(MedicationRegisterDoneRoute(returnsHome = opener == null || opener.hasRoute<HomeRoute>()))
    }
}

/** 04-06 직접 입력 / 수정 시트, 04-02 임시 화면에서 열면 닫기만 표시 */
private fun medicationEditSheet(): PlaceholderSheet = PlaceholderSheet(ScreenInfo.MEDICATION_EDIT_SHEET, emptyList())

/** 04-05에서 저장한 묶음의 id를 04-04에 돌려주는 값의 이름 */
private const val SAVED_BUNDLE_ID_KEY = "savedBundleId"

private const val MEDICATION_RECORD_TAB = "복약 기록 탭"
private const val EDIT = "수정하기"
private const val ADD_MEDICATION = "약 추가하기"
