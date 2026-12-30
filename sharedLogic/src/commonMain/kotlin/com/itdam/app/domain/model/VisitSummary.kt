package com.itdam.app.domain.model

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

/**
 * 03-09 진료 요약, 화면정의서 03-09 데이터 표 기준, 모두 선택 항목
 *
 * @param bloodPressure 혈압, 03-05 커닝페이퍼와 같은 값이고 고혈압으로 가는 진료일 때만
 * @param bloodSugar 혈당, 03-05 커닝페이퍼와 같은 값이고 당뇨병으로 가는 진료일 때만
 * @param heardExplanation 들은 설명, 적은 문장 그대로
 * @param medicationChange 약이 바뀌었는지, 고르지 않으면 null
 * @param nextVisit 다음 예약이 있는지, 고르지 않으면 null
 * @param nextVisitDate 다음 예약 날짜, [nextVisit]가 [NextVisitAnswer.SCHEDULED]일 때만
 * @param nextVisitTime 다음 예약 시각, 고르지 않으면 null
 * @param nextVisitPrepNote 검사 · 준비사항, 다음 진료 일정의 준비할 것이 됨
 * @param savedAt 요약을 저장한 때, 아직 저장하지 않았으면 null
 */
public data class VisitSummary(
    public val bloodPressure: BloodPressure? = null,
    public val bloodSugar: BloodSugar? = null,
    public val heardExplanation: String? = null,
    public val medicationChange: MedicationChange? = null,
    public val nextVisit: NextVisitAnswer? = null,
    public val nextVisitDate: LocalDate? = null,
    public val nextVisitTime: LocalTime? = null,
    public val nextVisitPrepNote: String? = null,
    public val savedAt: LocalDateTime? = null,
)

/** 03-09 "약이 바뀌었나요?" 선택지 */
public enum class MedicationChange {
    /** 그대로예요 */
    SAME,

    /** 바뀌었어요, 받은 약봉투 등록하기가 보임 */
    CHANGED,
}

/** 03-09 다음 예약 선택지 */
public enum class NextVisitAnswer {
    /** 없어요 */
    NONE,

    /** 있어요, 날짜 · 시각과 검사 · 준비사항 칸이 보임 */
    SCHEDULED,

    /** 아직 몰라요 */
    UNDECIDED,
}
