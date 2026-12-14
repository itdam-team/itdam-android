package com.itdam.app.navigation

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.remember
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.itdam.app.domain.model.QuestionnaireItem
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

/** 01 가입 · 문진 묶음의 화면 이동, 화면은 모두 임시 화면 */
internal fun NavGraphBuilder.signupGraph(navController: NavController) {
    composable<LoginRoute> {
        LoginScreen(onLoggedIn = navController::navigateAfterLogin)
    }
    composable<ServiceConsentRoute> {
        ServiceConsentScreen(
            onSaved = { navController.navigateOrReturn(BasicInfoInputRoute) },
            onBack = navController::navigateBackToLogin,
        )
    }
    composable<BasicInfoInputRoute> {
        val activity = LocalActivity.current
        BasicInfoScreen(
            onSaved = navController::navigateToQuestionnaireChecklist,
            // 시작 화면에서 바로 들어와 돌아갈 화면이 없으면 시스템 뒤로 가기처럼 앱을 닫음
            onBack = { if (!navController.popBackStack()) activity?.finish() },
        )
    }
    composable<QuestionnaireChecklistRoute> {
        // 홈이 쌓여 있으면 가입을 마친 뒤 05-01 건강 카드에서 들어온 것
        val isAfterSignup = remember { navController.isHomeInBackStack() }
        QuestionnaireChecklistScreen(
            isAfterSignup = isAfterSignup,
            onItemClick = { item, editing -> navController.navigateOrReturn(questionnaireItemRoute(item, editing)) },
            onBack = { navController.popBackStack() },
            onFinish = { navController.navigateToHome(healthCardExpanded = isAfterSignup) },
        )
    }
    composable<DiagnosedDiseaseRoute> { entry ->
        val route = entry.toRoute<DiagnosedDiseaseRoute>()
        DiagnosedDiseaseScreen(
            editing = route.editing,
            onGoToRecords = { navController.navigateOrReturn(DiseaseRecordRoute(editing = route.editing)) },
            onFinished = { navController.navigateAfterItemFinished(QuestionnaireItem.DIAGNOSED_DISEASE, route.editing) },
            onSkipped = navController::navigateAfterSkip,
            onBack = { navController.popBackStack() },
        )
    }
    composable<DiseaseRecordRoute> { entry ->
        val route = entry.toRoute<DiseaseRecordRoute>()
        DiseaseRecordScreen(
            onSaved = { navController.navigateAfterItemFinished(QuestionnaireItem.DIAGNOSED_DISEASE, route.editing) },
            onBack = { navController.popBackStack() },
        )
    }
    composable<DrugReactionRoute> { entry ->
        val route = entry.toRoute<DrugReactionRoute>()
        DrugReactionScreen(
            editing = route.editing,
            onSaved = { navController.navigateAfterItemFinished(QuestionnaireItem.DRUG_REACTION, route.editing) },
            onSkipped = navController::navigateAfterSkip,
            onBack = { navController.popBackStack() },
        )
    }
    composable<SurgeryRoute> { entry ->
        val route = entry.toRoute<SurgeryRoute>()
        SurgeryScreen(
            editing = route.editing,
            onSaved = { navController.navigateOrReturn(HospitalizationRoute(editing = route.editing)) },
            onSkipped = navController::navigateAfterSkip,
            onBack = { navController.popBackStack() },
        )
    }
    composable<HospitalizationRoute> { entry ->
        val route = entry.toRoute<HospitalizationRoute>()
        HospitalizationScreen(
            editing = route.editing,
            onSaved = { navController.navigateOrReturn(MedicalDeviceRoute(editing = route.editing)) },
            onSkipped = navController::navigateAfterSkip,
            onBack = { navController.popBackStack() },
        )
    }
    composable<MedicalDeviceRoute> { entry ->
        val route = entry.toRoute<MedicalDeviceRoute>()
        MedicalDeviceScreen(
            editing = route.editing,
            onSaved = { navController.navigateAfterItemFinished(QuestionnaireItem.SURGERY_HOSPITALIZATION, route.editing) },
            onSkipped = navController::navigateAfterSkip,
            onBack = { navController.popBackStack() },
        )
    }
    composable<CurrentMedicationRoute> {
        PlaceholderScreen(
            info = ScreenInfo.CURRENT_MEDICATION,
            actions =
                listOf(
                    PlaceholderAction(HAVE_MEDICATION, ScreenInfo.MEDICATION_REGISTER, CASE_NO_REGISTERED_MEDICATION) {
                        navController.navigateOrReturn(MedicationRegisterRoute)
                    },
                    PlaceholderAction(EDIT_MEDICATION, ScreenInfo.MEDICATION_CONFIRM) {
                        navController.navigateOrReturn(MedicationConfirmRoute)
                    },
                    PlaceholderAction(ADD_MEDICATION, ScreenInfo.MEDICATION_REGISTER) {
                        navController.navigateOrReturn(MedicationRegisterRoute)
                    },
                    PlaceholderAction(SKIP, ScreenInfo.QUESTIONNAIRE_CHECKLIST) {
                        navController.navigateToQuestionnaireChecklist()
                    },
                ) + finishItemActions(navController, GO_NEXT, QuestionnaireItem.CURRENT_MEDICATION),
        )
    }
    composable<QuestionnaireStepDoneRoute> { entry ->
        QuestionnaireStepDoneScreen(
            finishedItem = entry.toRoute<QuestionnaireStepDoneRoute>().item,
            onContinue = { next -> navController.navigateOrReturn(questionnaireItemRoute(next, editing = false)) },
            onBackToChecklist = navController::navigateToQuestionnaireChecklist,
        )
    }
}

/** 문진 항목 저장 시 두 경우, 처음 마쳤으면 01-13 단계 완료, 수정이면 01-04 문진 체크리스트로 이동 */
private fun finishItemActions(
    navController: NavController,
    text: String,
    item: QuestionnaireItem,
): List<PlaceholderAction> =
    listOf(
        PlaceholderAction(text, ScreenInfo.QUESTIONNAIRE_STEP_DONE, CASE_FIRST_TIME) {
            navController.navigateOrReturn(QuestionnaireStepDoneRoute(item))
        },
        PlaceholderAction(text, ScreenInfo.QUESTIONNAIRE_CHECKLIST, CASE_EDIT) {
            navController.navigateToQuestionnaireChecklist()
        },
    )

/** 문진 항목을 마친 뒤 이동, 처음 마쳤으면 01-13 단계 완료, 수정이면 01-04 문진 체크리스트 */
private fun NavController.navigateAfterItemFinished(
    item: QuestionnaireItem,
    editing: Boolean,
) {
    if (editing) navigateToQuestionnaireChecklist() else navigateOrReturn(QuestionnaireStepDoneRoute(item))
}

/** [건너뛰기]로 건너뜀을 저장한 뒤 이동, 뒤 번호의 미응답 항목을 처음 작성으로 열고 없으면 01-04 */
private fun NavController.navigateAfterSkip(nextItem: QuestionnaireItem?) {
    if (nextItem == null) navigateToQuestionnaireChecklist() else navigateOrReturn(questionnaireItemRoute(nextItem, editing = false))
}

/** 문진 항목의 첫 화면 라우트, [editing]이면 작성 완료 항목을 수정으로 엶 */
private fun questionnaireItemRoute(
    item: QuestionnaireItem,
    editing: Boolean,
): ItdamRoute =
    when (item) {
        QuestionnaireItem.DIAGNOSED_DISEASE -> DiagnosedDiseaseRoute(editing)
        QuestionnaireItem.DRUG_REACTION -> DrugReactionRoute(editing)
        QuestionnaireItem.SURGERY_HOSPITALIZATION -> SurgeryRoute(editing)
        QuestionnaireItem.CURRENT_MEDICATION -> CurrentMedicationRoute(editing)
    }

private const val GO_NEXT = "다음으로"
private const val HAVE_MEDICATION = "있어요"
private const val EDIT_MEDICATION = "약 내용 수정"
private const val ADD_MEDICATION = "약 추가하기"
private const val SKIP = "건너뛰기"

private const val CASE_FIRST_TIME = "처음 마쳤을 때"
private const val CASE_EDIT = "수정일 때"
private const val CASE_NO_REGISTERED_MEDICATION = "등록된 약이 없을 때"
