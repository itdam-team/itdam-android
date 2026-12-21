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
            actions =
                listOf(
                    PlaceholderAction(MEDICATION_LIST_TAB, ScreenInfo.MEDICATION_LIST) {
                        navController.replaceCurrent(MedicationListRoute)
                    },
                ) + medicationCheckActions() +
                    listOf(
                        PlaceholderAction(PLUS, ScreenInfo.MEDICATION_REGISTER) {
                            navController.navigateOrReturn(MedicationRegisterRoute)
                        },
                    ),
        )
    }
    composable<MedicationListRoute> {
        PlaceholderScreen(
            info = ScreenInfo.MEDICATION_LIST,
            actions =
                listOf(
                    PlaceholderAction(MEDICATION_RECORD_TAB, ScreenInfo.MEDICATION_RECORD) {
                        navController.replaceCurrent(MedicationRecordRoute)
                    },
                    // 화면정의서 04-02는 요소 설명([수정하기] → 04-06)과 예외(펼쳐서 [약 내용 수정] → 04-05)가 달라 두 길을 모두 둠
                    PlaceholderAction(EDIT, case = CASE_BY_ELEMENT_DESCRIPTION, sheet = medicationEditSheet()),
                    PlaceholderAction(EDIT_GROUP_CONTENT, ScreenInfo.MEDICATION_CONFIRM, CASE_GROUP_EXPANDED) {
                        navController.navigateOrReturn(MedicationConfirmRoute)
                    },
                    PlaceholderAction(ADD_MEDICATION, ScreenInfo.MEDICATION_REGISTER) {
                        navController.navigateOrReturn(MedicationRegisterRoute)
                    },
                ),
        )
    }
    composable<MedicationRegisterRoute> {
        PlaceholderScreen(
            info = ScreenInfo.MEDICATION_REGISTER,
            actions =
                listOf(
                    PlaceholderAction(REGISTER_BY_PHOTO, ScreenInfo.MEDICATION_CONFIRM) {
                        navController.navigateOrReturn(MedicationConfirmRoute)
                    },
                    PlaceholderAction(
                        ENTER_DIRECTLY,
                        sheet =
                            medicationEditSheet(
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
            actions =
                listOf(
                    PlaceholderAction(EDIT, sheet = medicationEditSheet()),
                    PlaceholderAction(SAVE, ScreenInfo.CURRENT_MEDICATION, CASE_FROM_QUESTIONNAIRE) {
                        navController.navigateOrReturn(CurrentMedicationRoute())
                    },
                    PlaceholderAction(SAVE, ScreenInfo.MEDICATION_REGISTER_DONE, CASE_AFTER_SIGNUP) {
                        navController.navigateOrReturn(MedicationRegisterDoneRoute)
                    },
                ),
        )
    }
    composable<MedicationRegisterDoneRoute> {
        // 임시 - 들어온 화면을 라우트 인자로 넘기게 되면 교체
        // 저장을 마친 04-05 대신 홈으로 이동, 화면정의서의 돌아갈 곳은 아래 버튼으로만 구분
        BackHandler { navController.navigateToHome() }
        PlaceholderScreen(
            info = ScreenInfo.MEDICATION_REGISTER_DONE,
            actions =
                listOf(
                    PlaceholderAction(GO_HOME, ScreenInfo.HOME, CASE_FROM_ADD_MENU) { navController.navigateToHome() },
                    PlaceholderAction(GO_HOME, ScreenInfo.MEDICATION_LIST, CASE_FROM_MEDICATION_LIST) {
                        navController.navigateOrReturn(MedicationListRoute)
                    },
                    PlaceholderAction(GO_HOME, ScreenInfo.VISIT_SUMMARY, CASE_FROM_VISIT_SUMMARY) {
                        // 적던 진료 요약이 남아 있는 화면으로 돌아감
                        if (!navController.popBackStack<VisitSummaryRoute>(inclusive = false)) navController.navigateToHome()
                    },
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
private const val EDIT_GROUP_CONTENT = "약 내용 수정"
private const val ADD_MEDICATION = "약 추가하기"
private const val REGISTER_BY_PHOTO = "약봉투 사진으로 등록"
private const val ENTER_DIRECTLY = "직접 입력"
private const val REGISTER_OR_EDIT = "약 등록하기"
private const val SAVE = "저장하기"
private const val GO_HOME = "홈으로"

private const val CASE_FROM_QUESTIONNAIRE = "문진에서 들어왔을 때"
private const val CASE_AFTER_SIGNUP = "가입 뒤 약 등록"
private const val CASE_BY_ELEMENT_DESCRIPTION = "요소 설명 기준"
private const val CASE_GROUP_EXPANDED = "묶음의 [수정하기]로 펼쳤을 때 · 예외 기준"
private const val CASE_FROM_ADD_MENU = "추가 메뉴에서 들어왔을 때"
private const val CASE_FROM_MEDICATION_LIST = "먹는 약에서 들어왔을 때 · 버튼 이름은 결정 필요"
private const val CASE_FROM_VISIT_SUMMARY = "진료 요약에서 들어왔을 때 · 버튼 이름은 결정 필요"
