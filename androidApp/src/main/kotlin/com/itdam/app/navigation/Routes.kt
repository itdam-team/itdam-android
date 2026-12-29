package com.itdam.app.navigation

import com.itdam.app.domain.model.QuestionnaireItem
import kotlinx.serialization.Serializable

/** 앱의 화면 이동 경로, 화면 번호와 이름은 [ScreenInfo]에 모음 */
internal sealed interface ItdamRoute

/** 번호 없는 시작 화면, 가입 단계를 확인해 첫 화면으로 이동 */
@Serializable
internal data object StartRoute : ItdamRoute

// 01 가입 · 문진
// 문진 항목 화면의 editing은 01-04에서 작성 완료 항목을 눌러 들어온 수정인지 여부
// 수정이면 저장 뒤 01-13 없이 01-04로 돌아가고, 항목 안의 다음 화면(01-06 · 01-09 · 01-10)에도 이어서 넘김

/** 01-01 로그인 */
@Serializable
internal data object LoginRoute : ItdamRoute

/** 01-02 서비스 이용 동의 */
@Serializable
internal data object ServiceConsentRoute : ItdamRoute

/** 01-03 기본 정보 입력 */
@Serializable
internal data object BasicInfoInputRoute : ItdamRoute

/** 01-04 문진 체크리스트 */
@Serializable
internal data object QuestionnaireChecklistRoute : ItdamRoute

/** 01-05 진단받은 병 1/4 */
@Serializable
internal data class DiagnosedDiseaseRoute(
    val editing: Boolean = false,
) : ItdamRoute

/** 01-06 병별 기록 */
@Serializable
internal data class DiseaseRecordRoute(
    val editing: Boolean = false,
) : ItdamRoute

/** 01-07 약 반응 2/4 */
@Serializable
internal data class DrugReactionRoute(
    val editing: Boolean = false,
) : ItdamRoute

/** 01-08 수술 3/4 */
@Serializable
internal data class SurgeryRoute(
    val editing: Boolean = false,
) : ItdamRoute

/** 01-09 입원 3/4 */
@Serializable
internal data class HospitalizationRoute(
    val editing: Boolean = false,
) : ItdamRoute

/** 01-10 의료기구 3/4 */
@Serializable
internal data class MedicalDeviceRoute(
    val editing: Boolean = false,
) : ItdamRoute

/** 01-12 지금 먹는 약 4/4 */
@Serializable
internal data class CurrentMedicationRoute(
    val editing: Boolean = false,
) : ItdamRoute

/** 01-13 단계 완료, [item]은 방금 마친 문진 항목 */
@Serializable
internal data class QuestionnaireStepDoneRoute(
    val item: QuestionnaireItem,
) : ItdamRoute

// 02 홈

/** 02-01 홈 */
@Serializable
internal data object HomeRoute : ItdamRoute

// 03 진료

/** 03-01 진료 전체보기 */
@Serializable
internal data object VisitListRoute : ItdamRoute

/**
 * 03-02 진료 일정 입력, [editingVisitId]가 있으면 그 진료의 수정 상태
 * [fromVisitSelect]면 03-04 진료 선택에서 들어와 저장 뒤 그 진료의 03-05 커닝페이퍼를 엶
 */
@Serializable
internal data class VisitScheduleInputRoute(
    val editingVisitId: String? = null,
    val fromVisitSelect: Boolean = false,
) : ItdamRoute

/** 03-02에서 새 일정을 저장한 뒤의 등록 완료 화면, 화면정의서에 번호 없음 (High fi 진료 추가 완료) */
@Serializable
internal data class VisitScheduleDoneRoute(
    val visitId: String,
) : ItdamRoute

/** 03-04 진료 선택 */
@Serializable
internal data object VisitSelectRoute : ItdamRoute

/**
 * 03-05 커닝페이퍼, [visitId] 진료의 질문 · 메모를 엶
 * [isWritingAhead]면 미리 적는 상태, 아니면 진료 중 상태로 열고 진료 시작을 기록
 */
@Serializable
internal data class CheatSheetRoute(
    val visitId: String,
    val isWritingAhead: Boolean,
) : ItdamRoute

/**
 * 03-09 진료 요약, [visitId] 진료의 수치와 요약을 엶
 * [fromPastVisit]이면 03-01의 지난 진료 카드로 들어와 [이 진료 기록 삭제]를 보여 줌
 */
@Serializable
internal data class VisitSummaryRoute(
    val visitId: String,
    val fromPastVisit: Boolean = false,
) : ItdamRoute

/** 03-10 완료 */
@Serializable
internal data object VisitDoneRoute : ItdamRoute

// 04 복약 · 약 등록

/** 04-01 복약 일정 · 복약 기록 */
@Serializable
internal data object MedicationRecordRoute : ItdamRoute

/** 04-02 복약 일정 · 먹는 약 */
@Serializable
internal data object MedicationListRoute : ItdamRoute

/** 04-04 무슨 약인가요? */
@Serializable
internal data object MedicationRegisterRoute : ItdamRoute

/**
 * 약봉투 촬영, 화면정의서에 번호 없음 (High fi 약봉투 촬영), [bundleName]은 04-04나 01-12에서 적은 묶음 이름
 * [isRetake]면 04-05의 [다시 촬영하기]로 들어와 읽은 뒤 04-05로 돌아감
 */
@Serializable
internal data class EnvelopeCaptureRoute(
    val bundleName: String,
    val isRetake: Boolean = false,
) : ItdamRoute

/**
 * 04-05 약봉투 내용이 맞나요?, 새로 등록하면 04-04나 01-12에서 적은 [bundleName], 저장된 약봉투를 고치면 [editingBundleId]
 * [fromPhoto]면 사진에서 읽은 약이 채워진 채로 엶, [resumesDraft]면 저장하기 전에 적던 내용으로 엶
 */
@Serializable
internal data class MedicationConfirmRoute(
    val bundleName: String? = null,
    val editingBundleId: String? = null,
    val fromPhoto: Boolean = false,
    val resumesDraft: Boolean = false,
) : ItdamRoute

/** 04-07 등록 완료, [returnsHome]이면 홈이나 02-02 추가 메뉴에서 들어온 등록이라 홈으로, 아니면 들어온 화면으로 돌아감 */
@Serializable
internal data class MedicationRegisterDoneRoute(
    val returnsHome: Boolean,
) : ItdamRoute

// 05 건강 카드, 05-01 건강 카드는 02-01 홈의 시트라 라우트 없음

/** 05-03 건강 카드 공개 설정 */
@Serializable
internal data object HealthCardSharingRoute : ItdamRoute

// 06 설정

/** 06-01 더보기(환경설정) */
@Serializable
internal data object MoreRoute : ItdamRoute

/** 06-02 정보수정 */
@Serializable
internal data object BasicInfoEditRoute : ItdamRoute

/** 06-03 알림 설정 */
@Serializable
internal data object NotificationSettingsRoute : ItdamRoute

/** 06-04 알림 */
@Serializable
internal data object NotificationsRoute : ItdamRoute

/** debug 빌드이면서 mock 저장소일 때만 쓰는 가입 단계 바꾸기 화면, 시작 화면 분기 확인용으로 화면정의서에 없음 */
@Serializable
internal data object DebugSignupStageRoute : ItdamRoute

/**
 * 화면정의서 12/15 반영판의 화면 번호와 이름, 라우트 화면 29장과 시트 · 팝업 · 메뉴 7장을 번호 순서로 정리
 * 시작 화면은 번호가 없어서, 05-02 웹 레포트는 앱 밖 화면이라 제외
 */
internal enum class ScreenInfo(
    internal val number: String,
    internal val title: String,
) {
    LOGIN("01-01", "로그인"),
    SERVICE_CONSENT("01-02", "서비스 이용 동의"),
    BASIC_INFO_INPUT("01-03", "기본 정보 입력"),
    QUESTIONNAIRE_CHECKLIST("01-04", "문진 체크리스트"),
    DIAGNOSED_DISEASE("01-05", "진단받은 병 1/4"),
    DISEASE_RECORD("01-06", "병별 기록"),
    DRUG_REACTION("01-07", "약 반응 2/4"),
    SURGERY("01-08", "수술 3/4"),
    HOSPITALIZATION("01-09", "입원 3/4"),
    MEDICAL_DEVICE("01-10", "의료기구 3/4"),
    YEAR_PICKER_SHEET("01-11", "연도 고르기 시트"),
    CURRENT_MEDICATION("01-12", "지금 먹는 약 4/4"),
    QUESTIONNAIRE_STEP_DONE("01-13", "단계 완료"),
    HOME("02-01", "홈"),
    ADD_MENU("02-02", "추가 메뉴"),
    AS_NEEDED_MEDICATION_DIALOG("02-03", "필요할 때 먹는 약 확인 팝업"),
    VISIT_LIST("03-01", "진료 전체보기"),
    VISIT_SCHEDULE_INPUT("03-02", "진료 일정 입력"),
    VISIT_CONFIRM_DIALOG("03-03", "진료 확인 팝업"),
    VISIT_SELECT("03-04", "진료 선택"),
    CHEAT_SHEET("03-05", "커닝페이퍼"),
    QR_SHORTCUT_SHEET("03-06", "QR 바로가기 시트"),
    VISIT_SUMMARY("03-09", "진료 요약"),
    VISIT_DONE("03-10", "완료"),
    MEDICATION_RECORD("04-01", "복약 일정 · 복약 기록"),
    MEDICATION_LIST("04-02", "복약 일정 · 먹는 약"),
    MEDICATION_REGISTER("04-04", "무슨 약인가요?"),
    MEDICATION_CONFIRM("04-05", "약봉투 내용이 맞나요?"),
    MEDICATION_EDIT_SHEET("04-06", "직접 입력 / 수정 시트"),
    MEDICATION_REGISTER_DONE("04-07", "등록 완료"),
    HEALTH_CARD("05-01", "건강 카드"),
    HEALTH_CARD_SHARING("05-03", "건강 카드 공개 설정"),
    MORE("06-01", "더보기(환경설정)"),
    BASIC_INFO_EDIT("06-02", "정보수정"),
    NOTIFICATION_SETTINGS("06-03", "알림 설정"),
    NOTIFICATIONS("06-04", "알림"),
}
