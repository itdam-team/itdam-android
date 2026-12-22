package com.itdam.app.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.remember
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.itdam.app.feature.medication.MedicationConfirmScreen
import com.itdam.app.feature.medication.MedicationRecordScreen
import com.itdam.app.feature.medication.MedicationRegisterDoneScreen
import com.itdam.app.feature.medication.MedicationRegisterScreen
import com.itdam.app.feature.medication.MedicationRegisterViewModel
import org.koin.compose.viewmodel.koinViewModel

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
    composable<MedicationRegisterRoute> {
        MedicationRegisterScreen(
            onEnterDirectly = { bundleName -> navController.navigateOrReturn(MedicationConfirmRoute(bundleName = bundleName)) },
            onEditBundle = { bundleId -> navController.navigateOrReturn(MedicationConfirmRoute(editingBundleId = bundleId)) },
            onNext = { navController.finishMedicationRegister() },
            onBack = { navController.popBackStack() },
        )
    }
    composable<MedicationConfirmRoute> { entry ->
        val route = entry.toRoute<MedicationConfirmRoute>()
        // 04-04에서 열었으면 다시 조회하지 않고 카드에 반영하도록 04-04의 ViewModel에 넘김, 04-02 · 01-12는 돌아와서 다시 조회
        val registerEntry =
            remember(entry) {
                navController.previousBackStackEntry?.takeIf { it.destination.hasRoute<MedicationRegisterRoute>() }
            }
        val registerViewModel = registerEntry?.let { koinViewModel<MedicationRegisterViewModel>(viewModelStoreOwner = it) }
        MedicationConfirmScreen(
            bundleName = route.bundleName,
            editingBundleId = route.editingBundleId,
            onSaved = { bundle ->
                if (route.editingBundleId == null) registerViewModel?.onBundleSaved(bundle) else registerViewModel?.onBundleUpdated(bundle)
                navController.popBackStack()
            },
            onDeleted = { bundleId ->
                registerViewModel?.onBundleDeleted(bundleId)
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

private const val MEDICATION_RECORD_TAB = "복약 기록 탭"
private const val EDIT = "수정하기"
private const val ADD_MEDICATION = "약 추가하기"
