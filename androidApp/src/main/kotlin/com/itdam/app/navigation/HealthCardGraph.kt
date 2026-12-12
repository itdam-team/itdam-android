package com.itdam.app.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

/** 05 건강 카드 묶음의 화면 이동, 건강 카드는 하단 바가 보이는 탭의 첫 화면 */
internal fun NavGraphBuilder.healthCardGraph(navController: NavController) {
    composable<HealthCardRoute> {
        PlaceholderScreen(
            info = ScreenInfo.HEALTH_CARD,
            actions = listOf(
                PlaceholderAction(MENU, ScreenInfo.MORE) { navController.navigateOrReturn(MoreRoute) },
                PlaceholderAction(BELL, ScreenInfo.NOTIFICATIONS) { navController.navigateOrReturn(NotificationsRoute) },
                PlaceholderAction(EDIT, ScreenInfo.QUESTIONNAIRE_CHECKLIST) {
                    navController.navigateToQuestionnaireChecklist()
                },
                PlaceholderAction(SHARING_SETTINGS, ScreenInfo.HEALTH_CARD_SHARING) {
                    navController.navigateOrReturn(HealthCardSharingRoute)
                },
                PlaceholderAction(
                    ASK_IN_VISIT,
                    case = CASE_HAS_VISIT_TODAY,
                    sheet = visitConfirmDialog(navController),
                ),
                PlaceholderAction(ASK_IN_VISIT, ScreenInfo.VISIT_SELECT, CASE_NO_VISIT_TODAY) {
                    navController.navigateOrReturn(VisitSelectRoute)
                },
                PlaceholderAction(COMPLETE_CARD, ScreenInfo.DIAGNOSED_DISEASE, CASE_FIRST_DIAGNOSED_DISEASE) {
                    navController.navigateOrReturn(DiagnosedDiseaseRoute)
                },
                PlaceholderAction(COMPLETE_CARD, ScreenInfo.DRUG_REACTION, CASE_FIRST_DRUG_REACTION) {
                    navController.navigateOrReturn(DrugReactionRoute)
                },
                PlaceholderAction(COMPLETE_CARD, ScreenInfo.SURGERY, CASE_FIRST_SURGERY_HOSPITALIZATION) {
                    navController.navigateOrReturn(SurgeryRoute)
                },
                PlaceholderAction(COMPLETE_CARD, ScreenInfo.CURRENT_MEDICATION, CASE_FIRST_CURRENT_MEDICATION) {
                    navController.navigateOrReturn(CurrentMedicationRoute)
                },
            ),
            bottomBar = mainTabBottomBar(ScreenInfo.HEALTH_CARD, navController),
        )
    }
    composable<HealthCardSharingRoute> {
        PlaceholderScreen(
            info = ScreenInfo.HEALTH_CARD_SHARING,
            actions = listOf(
                PlaceholderAction(AGREE_AND_CONTINUE, ScreenInfo.HEALTH_CARD, CASE_BEFORE_CONSENT_FROM_HEALTH_CARD) {
                    navController.navigateOrReturn(HealthCardRoute)
                },
                PlaceholderAction(AGREE_AND_CONTINUE, ScreenInfo.MORE, CASE_BEFORE_CONSENT_FROM_MORE) {
                    navController.navigateOrReturn(MoreRoute)
                },
            ),
        )
    }
}

private const val MENU = "≡"
private const val BELL = "종"
private const val EDIT = "편집"
private const val SHARING_SETTINGS = "공개 설정"
private const val ASK_IN_VISIT = "현재 진료중이신가요?"
private const val COMPLETE_CARD = "건강 카드를 완성해 주세요"
private const val AGREE_AND_CONTINUE = "동의하고 계속"

private const val CASE_HAS_VISIT_TODAY = "오늘 진료가 있을 때"
private const val CASE_NO_VISIT_TODAY = "오늘 진료가 없을 때"
private const val CASE_FIRST_DIAGNOSED_DISEASE = "첫 미응답 항목이 진단받은 병일 때"
private const val CASE_FIRST_DRUG_REACTION = "첫 미응답 항목이 약 반응일 때"
private const val CASE_FIRST_SURGERY_HOSPITALIZATION = "첫 미응답 항목이 수술·입원 경험일 때"
private const val CASE_FIRST_CURRENT_MEDICATION = "첫 미응답 항목이 지금 먹는 약일 때"
private const val CASE_BEFORE_CONSENT_FROM_HEALTH_CARD = "동의 전 · 건강 카드에서 들어왔을 때"
private const val CASE_BEFORE_CONSENT_FROM_MORE = "동의 전 · 더보기에서 들어왔을 때"
