package com.itdam.app.navigation

import androidx.activity.compose.BackHandler
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.itdam.app.domain.model.QuestionnaireItem

/** 01 가입 · 문진 묶음의 화면 이동, 화면은 모두 임시 화면 */
internal fun NavGraphBuilder.signupGraph(navController: NavController) {
    composable<LoginRoute> {
        PlaceholderScreen(
            info = ScreenInfo.LOGIN,
            actions =
                listOf(
                    PlaceholderAction(LOGIN_CONTINUE, ScreenInfo.SERVICE_CONSENT, CASE_NEW_ACCOUNT) {
                        navController.navigateOrReturn(ServiceConsentRoute)
                    },
                    PlaceholderAction(LOGIN_CONTINUE, ScreenInfo.BASIC_INFO_INPUT, CASE_BASIC_INFO_PENDING) {
                        navController.navigateOrReturn(BasicInfoInputRoute)
                    },
                    PlaceholderAction(LOGIN_CONTINUE, ScreenInfo.HOME, CASE_SIGNUP_COMPLETED) {
                        navController.navigateToHome()
                    },
                ),
        )
    }
    composable<ServiceConsentRoute> {
        PlaceholderScreen(
            info = ScreenInfo.SERVICE_CONSENT,
            actions =
                listOf(
                    PlaceholderAction(AGREE_AND_START, ScreenInfo.BASIC_INFO_INPUT) {
                        navController.navigateOrReturn(BasicInfoInputRoute)
                    },
                ),
        )
    }
    composable<BasicInfoInputRoute> {
        PlaceholderScreen(
            info = ScreenInfo.BASIC_INFO_INPUT,
            actions =
                listOf(
                    PlaceholderAction(NEXT, ScreenInfo.QUESTIONNAIRE_CHECKLIST) {
                        navController.navigateToQuestionnaireChecklist()
                    },
                ),
        )
    }
    composable<QuestionnaireChecklistRoute> {
        PlaceholderScreen(
            info = ScreenInfo.QUESTIONNAIRE_CHECKLIST,
            actions =
                listOf(
                    PlaceholderAction(ITEM_DIAGNOSED_DISEASE, ScreenInfo.DIAGNOSED_DISEASE) {
                        navController.navigateOrReturn(DiagnosedDiseaseRoute())
                    },
                    PlaceholderAction(ITEM_DRUG_REACTION, ScreenInfo.DRUG_REACTION) {
                        navController.navigateOrReturn(DrugReactionRoute())
                    },
                    PlaceholderAction(ITEM_SURGERY_HOSPITALIZATION, ScreenInfo.SURGERY) {
                        navController.navigateOrReturn(SurgeryRoute())
                    },
                    PlaceholderAction(ITEM_CURRENT_MEDICATION, ScreenInfo.CURRENT_MEDICATION) {
                        navController.navigateOrReturn(CurrentMedicationRoute())
                    },
                    PlaceholderAction(LATER_OR_HOME, ScreenInfo.HOME, CASE_DURING_SIGNUP) {
                        navController.navigateToHome()
                    },
                    // 화면정의서 01-04: 가입 뒤에는 [뒤로]와 아래 버튼 모두 건강 카드 시트가 펼쳐진 홈으로 돌아감
                    PlaceholderAction(LATER_OR_HOME, ScreenInfo.HEALTH_CARD, CASE_FROM_HEALTH_CARD) {
                        navController.navigateToHome(healthCardExpanded = true)
                    },
                ),
        )
    }
    composable<DiagnosedDiseaseRoute> { entry ->
        val route = entry.toRoute<DiagnosedDiseaseRoute>()
        PlaceholderScreen(
            info = ScreenInfo.DIAGNOSED_DISEASE,
            actions =
                skipActions(
                    navController,
                    listOf(SkipTarget.DRUG_REACTION, SkipTarget.SURGERY_HOSPITALIZATION, SkipTarget.CURRENT_MEDICATION),
                ) +
                    listOf(
                        PlaceholderAction(GO_NEXT, ScreenInfo.DISEASE_RECORD, CASE_HAS_DISEASE) {
                            navController.navigateOrReturn(DiseaseRecordRoute(editing = route.editing))
                        },
                        PlaceholderAction(GO_NEXT, ScreenInfo.QUESTIONNAIRE_STEP_DONE, CASE_NO_DISEASE_FIRST) {
                            navController.navigateOrReturn(QuestionnaireStepDoneRoute(QuestionnaireItem.DIAGNOSED_DISEASE))
                        },
                        PlaceholderAction(GO_NEXT, ScreenInfo.QUESTIONNAIRE_CHECKLIST, CASE_NO_DISEASE_EDIT) {
                            navController.navigateToQuestionnaireChecklist()
                        },
                    ),
        )
    }
    composable<DiseaseRecordRoute> {
        PlaceholderScreen(
            info = ScreenInfo.DISEASE_RECORD,
            actions =
                listOf(
                    PlaceholderAction(DIAGNOSED_YEAR, sheet = yearPickerSheet()),
                ) + finishItemActions(navController, SAVE_RECORD, QuestionnaireItem.DIAGNOSED_DISEASE),
        )
    }
    composable<DrugReactionRoute> {
        PlaceholderScreen(
            info = ScreenInfo.DRUG_REACTION,
            actions =
                skipActions(
                    navController,
                    listOf(SkipTarget.SURGERY_HOSPITALIZATION, SkipTarget.CURRENT_MEDICATION),
                ) + finishItemActions(navController, GO_NEXT, QuestionnaireItem.DRUG_REACTION),
        )
    }
    composable<SurgeryRoute> { entry ->
        val route = entry.toRoute<SurgeryRoute>()
        PlaceholderScreen(
            info = ScreenInfo.SURGERY,
            actions =
                listOf(
                    PlaceholderAction(SURGERY_YEAR, sheet = yearPickerSheet()),
                ) + skipActions(navController, surgeryStepSkipTargets) +
                    listOf(
                        PlaceholderAction(GO_NEXT, ScreenInfo.HOSPITALIZATION) {
                            navController.navigateOrReturn(HospitalizationRoute(editing = route.editing))
                        },
                    ),
        )
    }
    composable<HospitalizationRoute> { entry ->
        val route = entry.toRoute<HospitalizationRoute>()
        PlaceholderScreen(
            info = ScreenInfo.HOSPITALIZATION,
            actions =
                listOf(
                    PlaceholderAction(HOSPITALIZATION_YEAR, sheet = yearPickerSheet()),
                ) + skipActions(navController, surgeryStepSkipTargets) +
                    listOf(
                        PlaceholderAction(GO_NEXT, ScreenInfo.MEDICAL_DEVICE) {
                            navController.navigateOrReturn(MedicalDeviceRoute(editing = route.editing))
                        },
                    ),
        )
    }
    composable<MedicalDeviceRoute> {
        PlaceholderScreen(
            info = ScreenInfo.MEDICAL_DEVICE,
            actions =
                listOf(
                    PlaceholderAction(DEVICE_YEAR, sheet = yearPickerSheet()),
                ) + skipActions(navController, surgeryStepSkipTargets) +
                    finishItemActions(navController, GO_NEXT, QuestionnaireItem.SURGERY_HOSPITALIZATION),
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
    composable<QuestionnaireStepDoneRoute> {
        // 임시 - 화면정의서에 완료 화면 뒤로 규칙 나오면 교체
        // 저장을 마친 문진 항목 대신 [체크리스트로 돌아가기]와 같은 곳으로 이동
        BackHandler { navController.navigateToQuestionnaireChecklist() }
        PlaceholderScreen(
            info = ScreenInfo.QUESTIONNAIRE_STEP_DONE,
            actions =
                listOf(
                    PlaceholderAction(CONTINUE_WRITING, ScreenInfo.DIAGNOSED_DISEASE, CASE_NEXT_DIAGNOSED_DISEASE) {
                        navController.navigateOrReturn(DiagnosedDiseaseRoute())
                    },
                    PlaceholderAction(CONTINUE_WRITING, ScreenInfo.DRUG_REACTION, CASE_NEXT_DRUG_REACTION) {
                        navController.navigateOrReturn(DrugReactionRoute())
                    },
                    PlaceholderAction(CONTINUE_WRITING, ScreenInfo.SURGERY, CASE_NEXT_SURGERY_HOSPITALIZATION) {
                        navController.navigateOrReturn(SurgeryRoute())
                    },
                    PlaceholderAction(CONTINUE_WRITING, ScreenInfo.CURRENT_MEDICATION, CASE_NEXT_CURRENT_MEDICATION) {
                        navController.navigateOrReturn(CurrentMedicationRoute())
                    },
                    PlaceholderAction(BACK_TO_CHECKLIST, ScreenInfo.QUESTIONNAIRE_CHECKLIST) {
                        navController.navigateToQuestionnaireChecklist()
                    },
                ),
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

/**
 * [건너뛰기]의 경우별 이동, 건너뜀으로 저장하고 [laterItems] 중 다음 미응답 항목으로 이동
 * 남은 미응답 항목이 없으면 01-04 문진 체크리스트로 이동
 */
private fun skipActions(
    navController: NavController,
    laterItems: List<SkipTarget>,
): List<PlaceholderAction> =
    laterItems.map { target ->
        PlaceholderAction(SKIP, target.info, target.case) { navController.navigateOrReturn(target.route) }
    } +
        PlaceholderAction(SKIP, ScreenInfo.QUESTIONNAIRE_CHECKLIST, CASE_NO_UNANSWERED) {
            navController.navigateToQuestionnaireChecklist()
        }

/** [건너뛰기]로 갈 수 있는 뒤 번호의 문진 항목 */
private enum class SkipTarget(
    val case: String,
    val info: ScreenInfo,
    val route: ItdamRoute,
) {
    DRUG_REACTION(CASE_NEXT_DRUG_REACTION, ScreenInfo.DRUG_REACTION, DrugReactionRoute()),
    SURGERY_HOSPITALIZATION(CASE_NEXT_SURGERY_HOSPITALIZATION, ScreenInfo.SURGERY, SurgeryRoute()),
    CURRENT_MEDICATION(CASE_NEXT_CURRENT_MEDICATION, ScreenInfo.CURRENT_MEDICATION, CurrentMedicationRoute()),
}

// 임시 - 화면정의서에 01-08 · 01-09 · 01-10 [건너뛰기]의 갈 곳 나오면 교체
// 화면정의서에는 "전체 항목 건너뜀 처리"만 있어 01-07과 같게 뒤 번호의 미응답 항목으로 이동
private val surgeryStepSkipTargets: List<SkipTarget> = listOf(SkipTarget.CURRENT_MEDICATION)

/** 01-11 연도 고르기 시트, 고르면 시트만 닫히고 다른 화면으로 이동 없음 */
private fun yearPickerSheet(): PlaceholderSheet = PlaceholderSheet(ScreenInfo.YEAR_PICKER_SHEET)

private const val LOGIN_CONTINUE = "Google · 카카오로 계속하기"
private const val AGREE_AND_START = "동의하고 시작하기"
private const val NEXT = "다음"
private const val GO_NEXT = "다음으로"
private const val ITEM_DIAGNOSED_DISEASE = "1. 진단받은 병"
private const val ITEM_DRUG_REACTION = "2. 약 반응"
private const val ITEM_SURGERY_HOSPITALIZATION = "3. 수술·입원 경험"
private const val ITEM_CURRENT_MEDICATION = "4. 지금 먹는 약"
private const val LATER_OR_HOME = "나중에 마저 입력하기 · 홈으로"
private const val SAVE_RECORD = "작성 내용 저장"
private const val DIAGNOSED_YEAR = "진단 시기"
private const val SURGERY_YEAR = "수술 연도"
private const val HOSPITALIZATION_YEAR = "입원 연도"
private const val DEVICE_YEAR = "넣은 연도"
private const val HAVE_MEDICATION = "있어요"
private const val EDIT_MEDICATION = "약 내용 수정"
private const val ADD_MEDICATION = "약 추가하기"
private const val SKIP = "건너뛰기"
private const val CONTINUE_WRITING = "이어서 작성"
private const val BACK_TO_CHECKLIST = "체크리스트로 돌아가기"

private const val CASE_NEW_ACCOUNT = "처음 가입 · 동의 전 계정"
private const val CASE_BASIC_INFO_PENDING = "기본 정보 입력 전 계정"
private const val CASE_SIGNUP_COMPLETED = "가입을 마친 계정"
private const val CASE_DURING_SIGNUP = "가입할 때"
private const val CASE_FROM_HEALTH_CARD = "건강 카드에서 들어왔을 때"
private const val CASE_HAS_DISEASE = "있어요 · 병을 골랐을 때"
private const val CASE_NO_DISEASE_FIRST = "없어요 · 처음 마쳤을 때"
private const val CASE_NO_DISEASE_EDIT = "없어요 · 수정일 때"
private const val CASE_FIRST_TIME = "처음 마쳤을 때"
private const val CASE_EDIT = "수정일 때"
private const val CASE_NO_REGISTERED_MEDICATION = "등록된 약이 없을 때"
private const val CASE_NEXT_DIAGNOSED_DISEASE = "다음 미응답 항목이 진단받은 병일 때"
private const val CASE_NEXT_DRUG_REACTION = "다음 미응답 항목이 약 반응일 때"
private const val CASE_NEXT_SURGERY_HOSPITALIZATION = "다음 미응답 항목이 수술·입원 경험일 때"
private const val CASE_NEXT_CURRENT_MEDICATION = "다음 미응답 항목이 지금 먹는 약일 때"
private const val CASE_NO_UNANSWERED = "남은 미응답 항목이 없을 때"
