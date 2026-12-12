package com.itdam.app.navigation

import androidx.activity.compose.BackHandler
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

/** 04 복약 · 약 등록 묶음의 화면 이동, 04-01과 04-02는 한 페이지 안의 두 탭이라 서로 바꿔 끼움 */
internal fun NavGraphBuilder.medicationGraph(navController: NavController) {
    composable<MedicationRecordRoute> {
        PlaceholderScreen(
            info = ScreenInfo.MEDICATION_RECORD,
            actions = listOf(
                PlaceholderAction(MEDICATION_LIST_TAB, ScreenInfo.MEDICATION_LIST) {
                    navController.replaceCurrent(MedicationListRoute)
                },
            ) + medicationCheckActions() + listOf(
                PlaceholderAction(PLUS, ScreenInfo.MEDICATION_REGISTER) {
                    navController.navigateOrReturn(MedicationRegisterRoute)
                },
            ),
        )
    }
    composable<MedicationListRoute> {
        PlaceholderScreen(
            info = ScreenInfo.MEDICATION_LIST,
            actions = listOf(
                PlaceholderAction(MEDICATION_RECORD_TAB, ScreenInfo.MEDICATION_RECORD) {
                    navController.replaceCurrent(MedicationRecordRoute)
                },
                PlaceholderAction(EDIT, sheet = medicationEditSheet()),
                PlaceholderAction(ADD_MEDICATION, ScreenInfo.MEDICATION_REGISTER) {
                    navController.navigateOrReturn(MedicationRegisterRoute)
                },
            ),
        )
    }
    composable<MedicationRegisterRoute> {
        PlaceholderScreen(
            info = ScreenInfo.MEDICATION_REGISTER,
            actions = listOf(
                PlaceholderAction(REGISTER_BY_PHOTO, ScreenInfo.MEDICATION_CONFIRM) {
                    navController.navigateOrReturn(MedicationConfirmRoute)
                },
                PlaceholderAction(
                    ENTER_DIRECTLY,
                    sheet = medicationEditSheet(
                        PlaceholderAction(REGISTER_OR_EDIT, ScreenInfo.MEDICATION_CONFIRM) {
                            navController.navigateOrReturn(MedicationConfirmRoute)
                        },
                    ),
                ),
            ),
        )
    }
    composable<MedicationConfirmRoute> {
        PlaceholderScreen(
            info = ScreenInfo.MEDICATION_CONFIRM,
            actions = listOf(
                PlaceholderAction(EDIT, sheet = medicationEditSheet()),
                PlaceholderAction(SAVE, ScreenInfo.CURRENT_MEDICATION, CASE_FROM_QUESTIONNAIRE) {
                    navController.navigateOrReturn(CurrentMedicationRoute)
                },
                PlaceholderAction(SAVE, ScreenInfo.MEDICATION_REGISTER_DONE, CASE_AFTER_SIGNUP) {
                    navController.navigateOrReturn(MedicationRegisterDoneRoute)
                },
            ),
        )
    }
    composable<MedicationRegisterDoneRoute> {
        // 임시 - 화면정의서에 완료 화면 뒤로 규칙 나오면 교체
        // 저장을 마친 04-05 대신 [홈으로]와 같은 곳으로 이동
        BackHandler { navController.navigateToHome() }
        PlaceholderScreen(
            info = ScreenInfo.MEDICATION_REGISTER_DONE,
            actions = listOf(
                PlaceholderAction(GO_HOME, ScreenInfo.HOME) { navController.navigateToHome() },
            ),
        )
    }
}

/**
 * 04-06 직접 입력 / 수정 시트
 * 04-05·04-02에서 열면 저장 시 시트만 닫히고 연 화면에 반영되므로 닫기만 표시
 * 04-04에서 열면 등록한 약이 04-05에 쌓이므로 그 이동을 [actions]로 전달
 */
private fun medicationEditSheet(vararg actions: PlaceholderAction): PlaceholderSheet =
    PlaceholderSheet(ScreenInfo.MEDICATION_EDIT_SHEET, actions.toList())

private const val MEDICATION_LIST_TAB = "먹는 약 탭"
private const val MEDICATION_RECORD_TAB = "복약 기록 탭"
private const val PLUS = "[+]"
private const val EDIT = "수정하기"
private const val ADD_MEDICATION = "약 추가하기"
private const val REGISTER_BY_PHOTO = "약봉투 사진으로 등록"
private const val ENTER_DIRECTLY = "직접 입력"
private const val REGISTER_OR_EDIT = "약 등록하기"
private const val SAVE = "저장하기"
private const val GO_HOME = "홈으로"

private const val CASE_FROM_QUESTIONNAIRE = "문진에서 들어왔을 때"
private const val CASE_AFTER_SIGNUP = "가입 뒤 약 등록"
