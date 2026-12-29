// 화면정의서에 화면별 뒤로 규칙이 있는 01-02(→ 01-01), 03-01 · 03-10(→ 홈)은 그 규칙을 따름
// 01-09(→ 01-08)는 들어오는 곳이 01-08뿐이라 공통 규칙 "들어온 화면으로 돌아감"과 같음
// 임시 - 화면정의서에 나머지 뒤로 규칙 나오면 교체, 아래는 안드로이드 관례를 따름
// - 시작 화면 → 첫 화면, 로그인 · 가입 완료 → 홈, 로그아웃 · 탈퇴 → 로그인은 쌓인 화면을 모두 지움
//   시작 화면이 01-02 · 01-03으로 보낼 때는 로그인에서 들어온 것과 같게 아래에 01-01을 깖
// - 가려는 화면이 이미 쌓여 있으면 새로 쌓지 않고 그 화면까지 되돌아감 (홈 포함)
// - 01-04 문진 체크리스트가 쌓여 있지 않으면 위에 쌓인 문진 항목 · 01-13을 지우고 01-04를 둠
// - 01-13 [이어서 작성]과 [건너뛰기]로 여는 문진 항목은 01-04 바로 위에 쌓아, 항목 첫 화면의 뒤로는 01-04 (화면정의서 01-04 진입 경로)
// - 홈에서 뒤로는 겹친 메뉴 · 팝업 · 시트를 닫고 다 닫혀 있으면 앱 나가기, 그 밖은 들어온 화면으로 돌아감
// - 04-01 복약 기록과 04-02 먹는 약은 한 페이지 안의 두 탭이라 서로 바꿔 끼우고, 탭을 오가는 동안 각 탭의 상태를 유지
// - 03-04 진료 선택에서 들어온 03-02의 [일정 저장]은 03-05로 바꿔 끼워, 03-05에서 뒤로 가면 03-04
package com.itdam.app.navigation

import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import com.itdam.app.domain.model.InputDraftKey
import com.itdam.app.domain.model.SignupStage
import kotlinx.datetime.LocalDate
import kotlin.reflect.KClass

/** 쌓인 화면을 모두 지우고 [route]로 이동, 뒤로 가기로 돌아올 곳 없음 */
internal fun NavController.navigateClearingAll(route: ItdamRoute) {
    navigate(route) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}

/** 시작 화면에서 첫 화면으로 이동, 01-02 · 01-03이면 뒤로 가기로 01-01에 가도록 아래에 01-01을 깖 */
internal fun NavController.navigateFromStart(route: ItdamRoute) {
    if (route == ServiceConsentRoute || route == BasicInfoInputRoute) {
        navigateClearingAll(LoginRoute)
        navigate(route)
    } else {
        navigateClearingAll(route)
    }
}

/**
 * 01-01 로그인을 마친 뒤 가입 단계에 맞는 화면으로 이동
 * 가입을 마친 계정은 쌓인 화면을 모두 지우고 홈으로, 그 밖은 01-01 위에 01-02 · 01-03을 쌓음
 */
internal fun NavController.navigateAfterLogin(stage: SignupStage) {
    if (stage == SignupStage.COMPLETED) {
        navigateToHome()
    } else {
        navigateOrReturn(startDestinationOf(stage).route)
    }
}

/**
 * 앱을 쓰는 중에 로그인이 풀렸거나 되살아난 화면에 보관한 로그인이 없으면 쌓인 화면을 모두 지우고 01-01로 이동해 안내
 * 시작 화면은 가입 단계 조회로 직접 01-01에 보내고, 이미 01-01이면 갈 곳이 없으므로 그대로 둠
 */
internal fun NavController.navigateToExpiredLogin() {
    val destination = currentDestination ?: return
    if (destination.hasRoute<StartRoute>() || destination.hasRoute<LoginRoute>()) return
    navigateClearingAll(LoginRoute)
    currentBackStackEntry?.savedStateHandle?.set(LOGIN_EXPIRED_KEY, true)
}

/**
 * 서버의 가입 단계가 화면과 달라 요청이 거절되면 쌓인 화면을 모두 지우고 [stage]에 맞는 가입 화면으로 이동
 * 여러 요청이 함께 거절돼도 한 번만 이동하도록 이미 그 화면이면 그대로 둠
 * 시작 화면과 01-01은 가입 단계를 직접 받아 이동하므로 그대로 둠
 */
internal fun NavController.navigateToRemainingSignup(stage: SignupStage) {
    val destination = currentDestination ?: return
    val route = resolveStartRoute(stage)
    if (destination.hasRoute<StartRoute>() || destination.hasRoute<LoginRoute>() || destination.hasRoute(route::class)) return
    navigateFromStart(route)
}

/** [navigateToExpiredLogin]이 01-01에 남기는 값, 로그인이 풀렸다는 안내를 보여 줄지 여부 */
internal const val LOGIN_EXPIRED_KEY = "loginExpired"

/**
 * [entry] 화면을 닫고 들어온 화면으로 돌아감
 * 화면이 넘어가는 동안에도 떠나는 화면의 버튼이 눌리므로, [entry]가 이미 맨 위가 아니면 앞 화면까지 닫히지 않게 무시
 */
internal fun NavController.leave(entry: NavBackStackEntry) {
    if (isOnTop(entry)) popBackStack()
}

/** 01-01 로그인으로 돌아감, 시작 화면에서 바로 들어와 01-01이 쌓여 있지 않으면 쌓인 화면을 지우고 01-01을 엶 */
internal fun NavController.navigateBackToLogin() {
    if (!popBackStack(LoginRoute::class, inclusive = false)) {
        navigateClearingAll(LoginRoute)
    }
}

/** [route]와 같은 화면이 이미 쌓여 있으면 라우트 인자와 관계없이 그 화면까지 되돌아가고, 없으면 새로 쌓음 */
internal fun NavController.navigateOrReturn(route: ItdamRoute) {
    if (!popBackStack(route::class, inclusive = false)) {
        navigate(route) { launchSingleTop = true }
    }
}

/**
 * 홈이 쌓여 있으면 홈까지 되돌아가고, 가입을 막 마쳐 홈이 없으면 쌓인 화면을 모두 지우고 홈으로 이동
 * 화면정의서 02-01: 다른 화면에서 홈으로 올 때는 건강 카드 시트가 접힌 상태, [healthCardExpanded]면 펼친 상태
 * [selectedDate]가 있으면 홈의 달력과 약 구역을 그 날짜로 바꿈
 * [뒤로]로 홈에 돌아올 때는 이 함수를 거치지 않고, 시트에서 떠났으면 시트가 펼쳐진 그대로 보임
 */
internal fun NavController.navigateToHome(
    healthCardExpanded: Boolean = false,
    selectedDate: LocalDate? = null,
) {
    // popBackStack은 홈이 이미 맨 위면 꺼낸 화면이 없어 false를 돌려주므로 먼저 걸러 냄
    if (currentDestination?.hasRoute<HomeRoute>() == true) return
    if (!popBackStack(HomeRoute, inclusive = false)) {
        navigateClearingAll(HomeRoute)
    }
    currentBackStackEntry?.savedStateHandle?.set(HOME_ARRIVAL_KEY, healthCardExpanded)
    currentBackStackEntry?.savedStateHandle?.set(HOME_DATE_KEY, selectedDate?.toString())
}

/**
 * 푸시를 누르면 시트를 접고 [date]를 고른 홈으로 이동, 이미 홈이면 그 자리에서 날짜만 바꿈
 * 가입을 마치기 전이면 지금의 가입 화면을 그대로 두고, 입력 화면도 적던 내용이 사라지지 않게 그대로 둠
 * 03-09에서 적다가 연 약 등록의 04-07도 아래에 적던 내용이 남아 있어 그대로 둠
 */
internal fun NavController.navigateFromPush(date: LocalDate) {
    val destination = currentDestination ?: return
    if ((signupRoutes + inputRoutes).any { destination.hasRoute(it) }) return
    if (destination.hasRoute<MedicationRegisterDoneRoute>() && isInBackStack<VisitSummaryRoute>()) return
    navigateToHome(selectedDate = date)
    // 이미 홈이면 navigateToHome이 아무것도 하지 않으므로 여기서 남김
    currentBackStackEntry?.savedStateHandle?.set(HOME_ARRIVAL_KEY, false)
    currentBackStackEntry?.savedStateHandle?.set(HOME_DATE_KEY, date.toString())
}

/** 02-01 "작성하던 내용이 있어요"의 [이어서 쓰기], 적던 내용으로 채워질 화면을 엶 */
internal fun NavController.navigateToDraft(draft: InputDraftKey) {
    when (draft) {
        is InputDraftKey.Memo -> {
            navigateOrReturn(CheatSheetRoute(draft.visitId, isWritingAhead = true))
        }

        is InputDraftKey.Summary -> {
            navigateOrReturn(VisitSummaryRoute(draft.visitId))
        }

        InputDraftKey.Medication -> {
            // 저장하면 카드로 쌓이고 [다음으로]로 마치도록 아래에 04-04를 둠
            navigateOrReturn(MedicationRegisterRoute)
            navigate(MedicationConfirmRoute(resumesDraft = true)) { launchSingleTop = true }
        }
    }
}

/** 홈이 쌓여 있는지, 01-04 문진 체크리스트를 가입을 마친 뒤 연 것인지 가르는 데 씀 */
internal fun NavController.isHomeInBackStack(): Boolean = isInBackStack<HomeRoute>()

private inline fun <reified T : ItdamRoute> NavController.isInBackStack(): Boolean = runCatching { getBackStackEntry<T>() }.isSuccess

/** [navigateToHome]이 홈에 남기는 값, 건강 카드 시트를 펼친 채로 열지 여부 */
internal const val HOME_ARRIVAL_KEY = "homeArrivalHealthCardExpanded"

/** [navigateToHome]이 홈에 남기는 값, 홈에서 고를 날짜(ISO 형식) */
internal const val HOME_DATE_KEY = "homeArrivalDate"

/**
 * 01-04 문진 체크리스트로 이동
 * 05-01에서 문진 항목으로 바로 들어와 01-04가 쌓여 있지 않으면 문진 항목 · 01-13을 지우고 01-04를 둠
 * 01-04에서 뒤로 가면 끝낸 문진 화면이 아닌 문진을 연 화면으로 이동
 */
internal fun NavController.navigateToQuestionnaireChecklist() {
    if (popBackStack(QuestionnaireChecklistRoute, inclusive = false)) return
    while (currentDestination?.isQuestionnaire() == true) {
        popBackStack()
    }
    navigate(QuestionnaireChecklistRoute) { launchSingleTop = true }
}

/** 01-13 [이어서 작성] · [건너뛰기]로 다음 문진 항목을 엶, 01-04 위의 문진 화면을 지우고 쌓아 뒤로 가면 01-04 */
internal fun NavController.navigateToQuestionnaireItemFromChecklist(route: ItdamRoute) {
    navigateToQuestionnaireChecklist()
    navigate(route) { launchSingleTop = true }
}

/**
 * [entry] 화면을 [route]로 바꿔 끼움, 뒤로 가기는 [entry]가 들어온 화면으로 이동
 * [entry]가 이미 맨 위가 아니면 앞 화면이 지워지지 않게 무시
 */
internal fun NavController.replace(
    entry: NavBackStackEntry,
    route: ItdamRoute,
) {
    if (!isOnTop(entry)) return
    navigate(route) {
        popUpTo(entry.destination.id) { inclusive = true }
        launchSingleTop = true
    }
}

/**
 * 04-01 복약 기록과 04-02 먹는 약 탭을 바꿈, 지금 탭을 바꿔 끼우면서 상태를 저장하고 바꿀 탭에 저장된 상태가 있으면 되살림
 * 두 탭을 오가는 동안 보던 날짜 · 펼친 달력 · 펼친 묶음이 그대로 남음
 * 탭을 누른 [entry]가 이미 맨 위가 아니면 앞 화면이 지워지지 않게 무시
 */
internal fun NavController.switchMedicationTab(
    entry: NavBackStackEntry,
    route: ItdamRoute,
) {
    if (!isOnTop(entry)) return
    navigate(route) {
        popUpTo(entry.destination.id) {
            inclusive = true
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * 바깥에서 복약 일정의 [route] 탭으로 들어감, 이미 쌓여 있으면 그 화면까지 되돌아감
 * 새로 열 때는 전에 들어왔을 때 저장해 둔 두 탭의 상태를 지워 오늘부터 보임
 */
internal fun NavController.navigateToMedicationSchedule(route: ItdamRoute) {
    if (popBackStack(route::class, inclusive = false)) return
    clearBackStack(MedicationRecordRoute)
    clearBackStack(MedicationListRoute)
    navigate(route) { launchSingleTop = true }
}

/** [entry]가 아직 맨 위에 있는지, 거짓이면 이미 떠나고 있는 화면 */
internal fun NavController.isOnTop(entry: NavBackStackEntry): Boolean = currentBackStackEntry?.id == entry.id

private fun NavDestination.isQuestionnaire(): Boolean = questionnaireRoutes.any { hasRoute(it) }

/** 01-04에서 들어가는 문진 항목 화면과 01-13 단계 완료 */
private val questionnaireRoutes: List<KClass<out ItdamRoute>> =
    listOf(
        DiagnosedDiseaseRoute::class,
        DiseaseRecordRoute::class,
        DrugReactionRoute::class,
        SurgeryRoute::class,
        HospitalizationRoute::class,
        MedicalDeviceRoute::class,
        CurrentMedicationRoute::class,
        QuestionnaireStepDoneRoute::class,
    )

/** 가입을 마치기 전의 화면 */
private val signupRoutes: List<KClass<out ItdamRoute>> =
    listOf(StartRoute::class, LoginRoute::class, ServiceConsentRoute::class, BasicInfoInputRoute::class)

/** 가입을 마친 뒤 적거나 찍던 내용이 남는 화면, 저장하지 않고 떠나면 그 내용이 사라짐 */
private val inputRoutes: List<KClass<out ItdamRoute>> =
    listOf(
        DiagnosedDiseaseRoute::class,
        DiseaseRecordRoute::class,
        DrugReactionRoute::class,
        SurgeryRoute::class,
        HospitalizationRoute::class,
        MedicalDeviceRoute::class,
        CurrentMedicationRoute::class,
        VisitScheduleInputRoute::class,
        CheatSheetRoute::class,
        VisitSummaryRoute::class,
        MedicationRegisterRoute::class,
        EnvelopeCaptureRoute::class,
        MedicationConfirmRoute::class,
        BasicInfoEditRoute::class,
    )
