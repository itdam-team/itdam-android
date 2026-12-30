package com.itdam.app.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation.NavBackStackEntry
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
import com.itdam.app.feature.medication.MedicationRegisterHost
import com.itdam.app.feature.medication.MedicationRegisterScreen
import com.itdam.app.feature.medication.MedicationRegisterViewModel
import com.itdam.app.feature.questionnaire.CurrentMedicationViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** 04 복약 · 약 등록 묶음의 화면 이동, 04-01과 04-02는 한 페이지 안의 두 탭이라 상태를 남긴 채 서로 바꿔 끼움 */
internal fun NavGraphBuilder.medicationGraph(navController: NavController) {
    composable<MedicationRecordRoute> { entry ->
        MedicationRecordScreen(
            onBack = { navController.leave(entry) },
            onOpenMedicationList = { navController.switchMedicationTab(entry, MedicationListRoute) },
            onRegisterMedication = { navController.navigateOrReturn(MedicationRegisterRoute) },
        )
    }
    composable<MedicationListRoute> { entry ->
        MedicationListScreen(
            onBack = { navController.leave(entry) },
            onOpenMedicationRecord = { navController.switchMedicationTab(entry, MedicationRecordRoute) },
            onRegisterMedication = { navController.navigateOrReturn(MedicationRegisterRoute) },
            onEditBundle = { bundleId -> navController.navigateOrReturn(MedicationConfirmRoute(editingBundleId = bundleId)) },
        )
    }
    composable<MedicationRegisterRoute> { entry ->
        MedicationRegisterScreen(
            onCapture = { bundleName -> navController.navigateOrReturn(EnvelopeCaptureRoute(bundleName = bundleName)) },
            onEnterDirectly = { bundleName -> navController.navigateOrReturn(MedicationConfirmRoute(bundleName = bundleName)) },
            onEditBundle = { bundleId -> navController.navigateOrReturn(MedicationConfirmRoute(editingBundleId = bundleId)) },
            onResumeDraft = { navController.navigateOrReturn(MedicationConfirmRoute(resumesDraft = true)) },
            onNext = { navController.finishMedicationRegister(entry) },
            onBack = { navController.leave(entry) },
        )
    }
    composable<EnvelopeCaptureRoute> { entry ->
        val route = entry.toRoute<EnvelopeCaptureRoute>()
        // 읽은 약은 건강정보라 화면 이동 값에 담지 않고, 바로 아래 화면의 ViewModel에 메모리로 넘김
        val previousEntry = remember(entry) { navController.previousBackStackEntry }
        val registerHost = previousEntry?.let { medicationRegisterHostOf(it) }
        val confirmViewModel =
            previousEntry
                ?.takeIf { route.isRetake && it.destination.hasRoute<MedicationConfirmRoute>() }
                ?.let { confirmEntry ->
                    koinViewModel<MedicationConfirmViewModel>(
                        viewModelStoreOwner = confirmEntry,
                    ) { parametersOf(route.bundleName, null, null, false) }
                }
        EnvelopeCaptureScreen(
            onRead = { envelope ->
                if (route.isRetake) {
                    confirmViewModel?.applyEnvelope(envelope)
                    navController.leave(entry)
                } else {
                    registerHost?.holdEnvelope(envelope)
                    navController.replace(entry, MedicationConfirmRoute(bundleName = route.bundleName, fromPhoto = true))
                }
            },
            // 다시 촬영하다 직접 입력을 고르면 고치던 04-05의 목록으로 돌아감
            onEnterDirectly = {
                if (route.isRetake) {
                    navController.leave(entry)
                } else {
                    navController.replace(entry, MedicationConfirmRoute(bundleName = route.bundleName))
                }
            },
            onBack = { navController.leave(entry) },
        )
    }
    composable<MedicationConfirmRoute> { entry ->
        val route = entry.toRoute<MedicationConfirmRoute>()
        // 약봉투 등록을 시작한 화면에서 열었으면 그 화면에 결과를 넘김, 04-02는 돌아와서 다시 조회
        val previousEntry = remember(entry) { navController.previousBackStackEntry }
        val registerHost = previousEntry?.let { medicationRegisterHostOf(it) }
        MedicationConfirmScreen(
            bundleName = route.bundleName,
            editingBundleId = route.editingBundleId,
            envelope = if (route.fromPhoto) registerHost?.capturedEnvelope else null,
            resumesDraft = route.resumesDraft,
            onRetake = {
                navController.navigate(EnvelopeCaptureRoute(bundleName = route.bundleName.orEmpty(), isRetake = true)) {
                    launchSingleTop =
                        true
                }
            },
            onSaved = { bundle ->
                registerHost?.releaseEnvelope()
                if (route.editingBundleId == null) registerHost?.onBundleSaved(bundle) else registerHost?.onBundleUpdated(bundle)
                navController.leave(entry)
            },
            onDeleted = { bundleId ->
                registerHost?.onBundleDeleted(bundleId)
                navController.leave(entry)
            },
            onBack = {
                registerHost?.releaseEnvelope()
                navController.leave(entry)
            },
        )
    }
    composable<MedicationRegisterDoneRoute> { entry ->
        val returnsHome = entry.toRoute<MedicationRegisterDoneRoute>().returnsHome
        val finish: () -> Unit = { if (returnsHome) navController.navigateToHome() else navController.leave(entry) }
        BackHandler(onBack = finish)
        MedicationRegisterDoneScreen(returnsHome = returnsHome, onFinish = finish)
    }
}

/** [entry]가 약봉투 등록을 시작하는 화면이면 촬영 화면과 04-05의 결과를 받을 그 화면의 ViewModel, 아니면 null */
@Composable
private fun medicationRegisterHostOf(entry: NavBackStackEntry): MedicationRegisterHost? =
    when {
        entry.destination.hasRoute<MedicationRegisterRoute>() -> koinViewModel<MedicationRegisterViewModel>(viewModelStoreOwner = entry)
        entry.destination.hasRoute<CurrentMedicationRoute>() -> koinViewModel<CurrentMedicationViewModel>(viewModelStoreOwner = entry)
        else -> null
    }

/** 04-04 [다음으로], 04-07 등록 완료가 04-04를 바꿔 끼워 뒤로 가면 약 등록을 연 화면 */
private fun NavController.finishMedicationRegister(entry: NavBackStackEntry) {
    val opener = previousBackStackEntry?.destination
    replace(entry, MedicationRegisterDoneRoute(returnsHome = opener == null || opener.hasRoute<HomeRoute>()))
}
