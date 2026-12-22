package com.itdam.app.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.remember
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.itdam.app.feature.medication.EnvelopeCaptureScreen
import com.itdam.app.feature.medication.MedicationConfirmScreen
import com.itdam.app.feature.medication.MedicationConfirmViewModel
import com.itdam.app.feature.medication.MedicationListScreen
import com.itdam.app.feature.medication.MedicationRecordScreen
import com.itdam.app.feature.medication.MedicationRegisterDoneScreen
import com.itdam.app.feature.medication.MedicationRegisterScreen
import com.itdam.app.feature.medication.MedicationRegisterViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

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
        MedicationListScreen(
            onBack = { navController.popBackStack() },
            onOpenMedicationRecord = { navController.switchMedicationTab(MedicationRecordRoute) },
            onRegisterMedication = { navController.navigateOrReturn(MedicationRegisterRoute) },
            onEditBundle = { bundleId -> navController.navigateOrReturn(MedicationConfirmRoute(editingBundleId = bundleId)) },
        )
    }
    composable<MedicationRegisterRoute> {
        MedicationRegisterScreen(
            onCapture = { bundleName -> navController.navigateOrReturn(EnvelopeCaptureRoute(bundleName = bundleName)) },
            onEnterDirectly = { bundleName -> navController.navigateOrReturn(MedicationConfirmRoute(bundleName = bundleName)) },
            onEditBundle = { bundleId -> navController.navigateOrReturn(MedicationConfirmRoute(editingBundleId = bundleId)) },
            onNext = { navController.finishMedicationRegister() },
            onBack = { navController.popBackStack() },
        )
    }
    composable<EnvelopeCaptureRoute> { entry ->
        val route = entry.toRoute<EnvelopeCaptureRoute>()
        // 읽은 약은 건강정보라 화면 이동 값에 담지 않고, 바로 아래 화면의 ViewModel에 메모리로 넘김
        val previousEntry = remember(entry) { navController.previousBackStackEntry }
        val registerViewModel =
            previousEntry
                ?.takeIf { it.destination.hasRoute<MedicationRegisterRoute>() }
                ?.let { koinViewModel<MedicationRegisterViewModel>(viewModelStoreOwner = it) }
        val confirmViewModel =
            previousEntry
                ?.takeIf { route.isRetake && it.destination.hasRoute<MedicationConfirmRoute>() }
                ?.let { confirmEntry ->
                    koinViewModel<MedicationConfirmViewModel>(
                        viewModelStoreOwner = confirmEntry,
                    ) { parametersOf(route.bundleName, null, null) }
                }
        EnvelopeCaptureScreen(
            onRead = { envelope ->
                if (route.isRetake) {
                    confirmViewModel?.applyEnvelope(envelope)
                    navController.popBackStack()
                } else {
                    registerViewModel?.holdEnvelope(envelope)
                    navController.replaceCurrent(MedicationConfirmRoute(bundleName = route.bundleName, fromPhoto = true))
                }
            },
            // 다시 촬영하다 직접 입력을 고르면 고치던 04-05의 목록으로 돌아감
            onEnterDirectly = {
                if (route.isRetake) {
                    navController.popBackStack()
                } else {
                    navController.replaceCurrent(MedicationConfirmRoute(bundleName = route.bundleName))
                }
            },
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
            envelope = if (route.fromPhoto) registerViewModel?.capturedEnvelope else null,
            onRetake = {
                navController.navigate(EnvelopeCaptureRoute(bundleName = route.bundleName.orEmpty(), isRetake = true)) {
                    launchSingleTop =
                        true
                }
            },
            onSaved = { bundle ->
                registerViewModel?.releaseEnvelope()
                if (route.editingBundleId == null) registerViewModel?.onBundleSaved(bundle) else registerViewModel?.onBundleUpdated(bundle)
                navController.popBackStack()
            },
            onDeleted = { bundleId ->
                registerViewModel?.onBundleDeleted(bundleId)
                navController.popBackStack()
            },
            onBack = {
                registerViewModel?.releaseEnvelope()
                navController.popBackStack()
            },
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
