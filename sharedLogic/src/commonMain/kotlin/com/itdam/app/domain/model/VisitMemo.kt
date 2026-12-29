package com.itdam.app.domain.model

import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable

/**
 * 03-05 커닝페이퍼에 적는 진료 메모, 화면정의서 03-05 데이터 표 기준
 *
 * @param questions 질문, 항목마다 글자 한 건이고 적은 순서를 지킴
 * @param notes 메모, 항목마다 처음 저장한 시각을 함께 둠
 * @param bloodPressure 혈압, 고혈압으로 가는 진료일 때만
 * @param bloodSugar 혈당, 당뇨병으로 가는 진료일 때만
 */
public data class VisitMemo(
    public val questions: List<String> = emptyList(),
    public val notes: List<VisitMemoNote> = emptyList(),
    public val bloodPressure: BloodPressure? = null,
    public val bloodSugar: BloodSugar? = null,
)

/**
 * 메모 항목 하나
 *
 * @param writtenAt 이 항목을 처음 저장한 시각, 고쳐도 바뀌지 않음, 아직 저장하지 않은 새 항목은 null
 */
@Serializable
public data class VisitMemoNote(
    public val text: String,
    public val writtenAt: LocalDateTime? = null,
)

/** 혈압, 단위 mmHg, 수축기와 이완기를 둘 다 적어야 저장 */
public data class BloodPressure(
    public val systolic: Int,
    public val diastolic: Int,
)

/**
 * 혈당, 단위 mg/dL
 *
 * @param timing 공복 / 식후, 값을 적었을 때만 남김
 */
public data class BloodSugar(
    public val value: Int,
    public val timing: BloodSugarTiming? = null,
)

/** 혈당을 잰 때 */
public enum class BloodSugarTiming {
    /** 공복 */
    FASTING,

    /** 식후 */
    AFTER_MEAL,
}
