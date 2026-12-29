package com.itdam.app.domain.model

import com.itdam.app.domain.rule.MedicationDraft
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** 저장 버튼을 누르기 전에 적던 내용, 앱이 꺼졌다 켜져도 이어서 쓰도록 기기에만 둠 */
@Serializable
public sealed interface InputDraft {
    /** 같은 것끼리 하나만 두는 기준 */
    public val key: InputDraftKey
}

/** 적던 내용의 종류와 진료, 진료 메모와 요약은 진료마다 하나씩이고 새 약 등록은 하나만 둠 */
@Serializable
public sealed interface InputDraftKey {
    @Serializable
    @SerialName("visit_memo")
    public data class Memo(
        public val visitId: String,
    ) : InputDraftKey

    @Serializable
    @SerialName("visit_summary")
    public data class Summary(
        public val visitId: String,
    ) : InputDraftKey

    @Serializable
    @SerialName("medication")
    public data object Medication : InputDraftKey
}

/** 03-05 커닝페이퍼의 미리 적는 상태에서 적던 질문 · 메모 · 수치 */
@Serializable
@SerialName("visit_memo")
public data class VisitMemoDraft(
    public val visitId: String,
    public val questions: List<String>,
    public val notes: List<VisitMemoNote>,
    public val vitals: VitalsDraft,
) : InputDraft {
    override val key: InputDraftKey get() = InputDraftKey.Memo(visitId)
}

/** 03-09 진료 요약에서 적던 수치 · 들은 설명 · 약 변경 여부 · 다음 예약 */
@Serializable
@SerialName("visit_summary")
public data class VisitSummaryDraft(
    public val visitId: String,
    public val vitals: VitalsDraft,
    public val heardExplanation: String,
    public val medicationChange: MedicationChange?,
    public val nextVisit: NextVisitAnswer?,
    public val nextVisitDate: LocalDate?,
    public val nextVisitTime: LocalTime?,
    public val nextVisitPrepNote: String,
) : InputDraft {
    override val key: InputDraftKey get() = InputDraftKey.Summary(visitId)
}

/** 04-05에서 새로 등록하던 약봉투, 04-06 시트에서 목록에 넣은 약까지만 남김 */
@Serializable
@SerialName("medication")
public data class MedicationBundleDraft(
    public val bundleName: String,
    public val startDate: LocalDate,
    public val isNotificationEnabled: Boolean?,
    public val medications: List<MedicationDraft>,
) : InputDraft {
    override val key: InputDraftKey get() = InputDraftKey.Medication
}

/** 수치 칸에 적힌 글자 그대로, 혈압을 하나만 적은 것도 남김 */
@Serializable
public data class VitalsDraft(
    public val systolicText: String = "",
    public val diastolicText: String = "",
    public val bloodSugarText: String = "",
    public val bloodSugarTiming: BloodSugarTiming? = null,
)
