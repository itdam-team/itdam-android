package com.itdam.app.navigation

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.feature.questionnaire.CurrentMedicationScreen
import com.itdam.app.feature.questionnaire.DiagnosedDiseaseScreen
import com.itdam.app.feature.questionnaire.DiseaseRecordScreen
import com.itdam.app.feature.questionnaire.DrugReactionScreen
import com.itdam.app.feature.questionnaire.HospitalizationScreen
import com.itdam.app.feature.questionnaire.MedicalDeviceScreen
import com.itdam.app.feature.questionnaire.QuestionnaireChecklistScreen
import com.itdam.app.feature.questionnaire.QuestionnaireStepDoneScreen
import com.itdam.app.feature.questionnaire.SurgeryScreen
import com.itdam.app.feature.signup.BasicInfoScreen
import com.itdam.app.feature.signup.LoginScreen
import com.itdam.app.feature.signup.ServiceConsentScreen

/** 01 가입 · 문진 묶음의 화면 이동, [onLoggedIn]은 01-01 로그인을 마친 직후 화면을 옮기기 전에 부름 */
internal fun NavGraphBuilder.signupGraph(
    navController: NavController,
    onLoggedIn: () -> Unit,
) {
    composable<LoginRoute> { entry ->
        val isLoginExpired by entry.savedStateHandle.getStateFlow(LOGIN_EXPIRED_KEY, false).collectAsState()
        LoginScreen(
            onLoggedIn = { stage ->
                onLoggedIn()
                navController.navigateAfterLogin(stage)
            },
            isLoginExpired = isLoginExpired,
            onLoginExpiredShown = { entry.savedStateHandle[LOGIN_EXPIRED_KEY] = false },
            acceptsInput = { navController.isOnTop(entry) },
        )
    }
    composable<ServiceConsentRoute> {
        ServiceConsentScreen(
            onSaved = { navController.navigateOrReturn(BasicInfoInputRoute) },
            onBack = navController::navigateBackToLogin,
        )
    }
    composable<BasicInfoInputRoute> { entry ->
        BasicInfoScreen(
            onSaved = navController::navigateToQuestionnaireChecklist,
            onBack = { navController.leave(entry) },
        )
    }
    composable<QuestionnaireChecklistRoute> { entry ->
        // 홈이 쌓여 있으면 가입을 마친 뒤 05-01 건강 카드에서 들어온 것
        val isAfterSignup = remember { navController.isHomeInBackStack() }
        QuestionnaireChecklistScreen(
            isAfterSignup = isAfterSignup,
            onItemClick = { item, editing -> navController.navigateOrReturn(questionnaireItemRoute(item, editing)) },
            onBack = { navController.leave(entry) },
            onFinish = { navController.navigateToHome(healthCardExpanded = isAfterSignup) },
        )
    }
    composable<DiagnosedDiseaseRoute> { entry ->
        val route = entry.toRoute<DiagnosedDiseaseRoute>()
        DiagnosedDiseaseScreen(
            onGoToRecords = { navController.navigateOrReturn(DiseaseRecordRoute(editing = route.editing)) },
            onFinished = { navController.navigateAfterItemFinished(QuestionnaireItem.DIAGNOSED_DISEASE, route.editing) },
            onSkipped = navController::navigateAfterSkip,
            onBack = { navController.leave(entry) },
        )
    }
    composable<DiseaseRecordRoute> { entry ->
        val route = entry.toRoute<DiseaseRecordRoute>()
        DiseaseRecordScreen(
            onSaved = { navController.navigateAfterItemFinished(QuestionnaireItem.DIAGNOSED_DISEASE, route.editing) },
            onBack = { navController.leave(entry) },
        )
    }
    composable<DrugReactionRoute> { entry ->
        val route = entry.toRoute<DrugReactionRoute>()
        DrugReactionScreen(
            onSaved = { navController.navigateAfterItemFinished(QuestionnaireItem.DRUG_REACTION, route.editing) },
            onSkipped = navController::navigateAfterSkip,
            onBack = { navController.leave(entry) },
        )
    }
    composable<SurgeryRoute> { entry ->
        val route = entry.toRoute<SurgeryRoute>()
        SurgeryScreen(
            onSaved = { navController.navigateOrReturn(HospitalizationRoute(editing = route.editing)) },
            onSkipped = navController::navigateAfterSkip,
            onBack = { navController.leave(entry) },
        )
    }
    composable<HospitalizationRoute> { entry ->
        val route = entry.toRoute<HospitalizationRoute>()
        HospitalizationScreen(
            onSaved = { navController.navigateOrReturn(MedicalDeviceRoute(editing = route.editing)) },
            onSkipped = navController::navigateAfterSkip,
            onBack = { navController.leave(entry) },
        )
    }
    composable<MedicalDeviceRoute> { entry ->
        val route = entry.toRoute<MedicalDeviceRoute>()
        MedicalDeviceScreen(
            onSaved = { navController.navigateAfterItemFinished(QuestionnaireItem.SURGERY_HOSPITALIZATION, route.editing) },
            onSkipped = navController::navigateAfterSkip,
            onBack = { navController.leave(entry) },
        )
    }
    composable<CurrentMedicationRoute> { entry ->
        val route = entry.toRoute<CurrentMedicationRoute>()
        CurrentMedicationScreen(
            onCapture = { bundleName -> navController.navigateOrReturn(EnvelopeCaptureRoute(bundleName = bundleName)) },
            onEnterDirectly = { bundleName -> navController.navigateOrReturn(MedicationConfirmRoute(bundleName = bundleName)) },
            onEditBundle = { bundleId -> navController.navigateOrReturn(MedicationConfirmRoute(editingBundleId = bundleId)) },
            onResumeDraft = { navController.navigateOrReturn(MedicationConfirmRoute(resumesDraft = true)) },
            onSaved = { navController.navigateAfterItemFinished(QuestionnaireItem.CURRENT_MEDICATION, route.editing) },
            onSkipped = navController::navigateToQuestionnaireChecklist,
            onBack = { navController.leave(entry) },
        )
    }
    composable<QuestionnaireStepDoneRoute> { entry ->
        QuestionnaireStepDoneScreen(
            finishedItem = entry.toRoute<QuestionnaireStepDoneRoute>().item,
            onContinue = { next -> navController.navigateToQuestionnaireItemFromChecklist(questionnaireItemRoute(next, editing = false)) },
            onBackToChecklist = navController::navigateToQuestionnaireChecklist,
        )
    }
}

/** 문진 항목을 마친 뒤 이동, 처음 마쳤으면 01-13 단계 완료, 수정이면 01-04 문진 체크리스트 */
private fun NavController.navigateAfterItemFinished(
    item: QuestionnaireItem,
    editing: Boolean,
) {
    if (editing) navigateToQuestionnaireChecklist() else navigateToStepDone(item)
}

/** 01-13 단계 완료로 이동, 앞서 마친 항목의 01-13이 쌓여 있으면 지우고 방금 마친 [item]으로 새로 쌓음 */
private fun NavController.navigateToStepDone(item: QuestionnaireItem) {
    popBackStack(QuestionnaireStepDoneRoute::class, inclusive = true)
    navigate(QuestionnaireStepDoneRoute(item)) { launchSingleTop = true }
}

/** [건너뛰기]로 건너뜀을 저장한 뒤 이동, 뒤 번호의 미응답 항목을 처음 작성으로 열고 없으면 01-04 */
private fun NavController.navigateAfterSkip(nextItem: QuestionnaireItem?) {
    if (nextItem ==
        null
    ) {
        navigateToQuestionnaireChecklist()
    } else {
        navigateToQuestionnaireItemFromChecklist(questionnaireItemRoute(nextItem, editing = false))
    }
}

/** 문진 항목의 첫 화면 라우트, [editing]이면 작성 완료 항목을 수정으로 엶 */
internal fun questionnaireItemRoute(
    item: QuestionnaireItem,
    editing: Boolean,
): ItdamRoute =
    when (item) {
        QuestionnaireItem.DIAGNOSED_DISEASE -> DiagnosedDiseaseRoute(editing)
        QuestionnaireItem.DRUG_REACTION -> DrugReactionRoute(editing)
        QuestionnaireItem.SURGERY_HOSPITALIZATION -> SurgeryRoute(editing)
        QuestionnaireItem.CURRENT_MEDICATION -> CurrentMedicationRoute(editing)
    }
