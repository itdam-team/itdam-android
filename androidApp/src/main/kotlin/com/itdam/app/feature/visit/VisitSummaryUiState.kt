package com.itdam.app.feature.visit

import com.itdam.app.domain.model.MedicationChange
import com.itdam.app.domain.model.NextVisitAnswer
import com.itdam.app.domain.model.VisitDisease
import com.itdam.app.domain.model.VisitSummary
import com.itdam.app.domain.rule.VitalsInputProblem
import com.itdam.app.domain.rule.isNextVisitEditable
import com.itdam.app.domain.rule.normalized
import com.itdam.app.domain.rule.showsNextVisitFields
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * 03-09 진료 요약 상태, 달력 시트 · 시간 칩 · 확인 팝업도 이 화면의 상태로 둠
 *
 * @param today 다음 예약 날짜로 고를 수 있는 첫날
 * @param disease 이 진료의 병, 수치 칸을 정함
 * @param saved 불러온 요약, 저장한 적이 없으면 03-05에서 적은 수치만 채워진 값
 * @param nextVisitDate [있어요]를 골랐을 때의 다음 예약 날짜, 다른 답으로 바꿔도 화면에 있는 동안은 남김
 * @param isMissingDialogOpen 이미 삭제된 진료라 안내 팝업을 띄웠는지
 * @param leaveTarget 저장하지 않은 입력이 있어 "저장하지 않고 나갈까요?" 팝업을 띄운 나가기 버튼
 */
internal data class VisitSummaryUiState(
    val today: LocalDate,
    val disease: VisitDisease? = null,
    val saved: VisitSummary = VisitSummary(),
    val vitals: VitalsInput = VitalsInput(),
    val heardExplanation: String = "",
    val medicationChange: MedicationChange? = null,
    val nextVisit: NextVisitAnswer? = null,
    val nextVisitDate: LocalDate? = null,
    val nextVisitTime: LocalTime? = null,
    val nextVisitPrepNote: String = "",
    val isCalendarOpen: Boolean = false,
    val isTimeChipsOpen: Boolean = false,
    val isEndDialogOpen: Boolean = false,
    val isDeleteDialogOpen: Boolean = false,
    val isMissingDialogOpen: Boolean = false,
    val leaveTarget: VisitSummaryLeaveTarget? = null,
    val isLoading: Boolean = true,
    val isLoadFailed: Boolean = false,
    val isSaving: Boolean = false,
) {
    val showsBloodPressure: Boolean get() = disease == VisitDisease.HYPERTENSION
    val showsBloodSugar: Boolean get() = disease == VisitDisease.DIABETES
    val showsMedicationRegister: Boolean get() = medicationChange == MedicationChange.CHANGED
    val showsNextVisitFields: Boolean get() = nextVisit.showsNextVisitFields

    /** 다음 예약의 칩과 칸을 고칠 수 있는지, 저장된 다음 예약이 오늘이거나 지났으면 보기만 함 */
    val canEditNextVisit: Boolean get() = isNextVisitEditable(savedNextVisitDate = saved.nextVisitDate, today = today)

    /** 수치 칸 때문에 [저장하기]를 누를 수 없는 이유, 버튼 위에 한 줄로 표시 */
    val vitalsProblem: VitalsInputProblem? get() = vitals.problem(disease, savedBloodPressure = saved.bloodPressure)

    /** 확인 팝업이 하나라도 열려 있는지, 버튼을 거의 동시에 눌러도 팝업이 뜬 채 저장되지 않게 하는 데 씀 */
    val isAnyDialogOpen: Boolean
        get() = leaveTarget != null || isDeleteDialogOpen || isEndDialogOpen

    val canSave: Boolean get() = vitalsProblem == null && !isSaving

    /** 화면에 남은 칸으로 만든 저장할 값 */
    val editedSummary: VisitSummary
        get() =
            VisitSummary(
                bloodPressure = if (showsBloodPressure) vitals.bloodPressure else null,
                bloodSugar = if (showsBloodSugar) vitals.bloodSugar else null,
                heardExplanation = heardExplanation,
                medicationChange = medicationChange,
                nextVisit = nextVisit,
                nextVisitDate = nextVisitDate,
                nextVisitTime = nextVisitTime,
                nextVisitPrepNote = nextVisitPrepNote,
            ).normalized()

    /** 불러온 값과 다르게 고친 칸이 있는지, 수치는 혈압을 하나만 적은 때도 찾도록 칸의 글자로 견줌 */
    val hasUnsavedChanges: Boolean
        get() =
            !isLoading && !isLoadFailed &&
                (
                    vitals != vitalsInputOf(saved.bloodPressure, saved.bloodSugar) ||
                        editedSummary.withoutVitals() != saved.normalized().withoutVitals()
                )
}

private fun VisitSummary.withoutVitals(): VisitSummary = copy(bloodPressure = null, bloodSugar = null, savedAt = null)

/** 03-09에서 화면을 나가는 버튼 */
internal enum class VisitSummaryLeaveTarget {
    /** [뒤로] · 시스템 뒤로 가기, 들어온 화면으로 이동 */
    BACK,

    /** [×], 진료 흐름을 닫고 홈 */
    CLOSE,
}

/** 03-09 진료 요약에서 화면 밖으로 알리는 일 */
internal sealed interface VisitSummaryEvent {
    /** 요약이 저장됨, 03-10 완료로 이동 */
    data object Saved : VisitSummaryEvent

    /** 진료 기록이 지워짐, 03-01 진료 전체보기로 이동 */
    data object Deleted : VisitSummaryEvent

    /** 고른 다음 예약 날짜가 지나 저장이 거절됨, 날짜를 비우고 다시 고르라는 토스트 표시 */
    data object NextVisitDatePassed : VisitSummaryEvent

    /** 저장이나 삭제에 실패해 이 화면에 머물고 "저장하지 못했어요" 토스트 표시 */
    data object SaveFailed : VisitSummaryEvent
}
