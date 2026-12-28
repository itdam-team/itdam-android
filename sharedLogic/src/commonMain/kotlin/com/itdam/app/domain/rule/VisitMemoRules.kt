package com.itdam.app.domain.rule

import com.itdam.app.domain.model.VisitMemo

/**
 * 03-05 커닝페이퍼 미리 적는 화면의 입력 한도
 * 임시 - 진료 메모 API 배포되면 교체, 수치 범위는 API 명세 v0.3.1 `BloodPressure` · `Glucose`
 */
public object VisitMemoLimits {
    /** 질문 · 메모 각각의 최대 항목 수 */
    public const val MAX_ITEMS: Int = 10

    /** 항목 하나의 최대 글자 수, 10개를 줄바꿈으로 이어도 API 명세 `Memo` 1000자 안 */
    public const val ITEM_MAX_LENGTH: Int = 90

    /** 수축기 범위 */
    public const val SYSTOLIC_MIN: Int = 40
    public const val SYSTOLIC_MAX: Int = 300

    /** 이완기 범위 */
    public const val DIASTOLIC_MIN: Int = 20
    public const val DIASTOLIC_MAX: Int = 200

    /** 혈당 범위 */
    public const val BLOOD_SUGAR_MIN: Int = 10
    public const val BLOOD_SUGAR_MAX: Int = 1000
}

/** [+ 추가하기]를 누를 수 있는지, 항목이 한도보다 적어야 함 */
public fun canAddMemoItem(itemCount: Int): Boolean = itemCount < VisitMemoLimits.MAX_ITEMS

/** 항목 칸을 지우면 칸이 사라지는지, 칸이 하나만 남으면 칸은 남기고 글만 지움 */
public fun removesMemoItemRow(itemCount: Int): Boolean = itemCount > 1

/** 칸 안 ⓧ를 보일지, 칸이 하나만 남았으면 글자가 있을 때만 */
public fun isMemoItemClearVisible(
    itemCount: Int,
    text: String,
): Boolean = removesMemoItemRow(itemCount) || text.isNotEmpty()

/** 수치 칸 때문에 [저장하기]를 누를 수 없는 이유 */
public enum class VitalsInputProblem {
    /** 수축기와 이완기 가운데 하나만 적음 */
    BLOOD_PRESSURE_INCOMPLETE,

    /** 수축기나 이완기가 범위 밖 */
    BLOOD_PRESSURE_OUT_OF_RANGE,

    /** 저장한 혈압을 비움, 서버에서 혈압은 고칠 수만 있고 지울 수 없음 */
    BLOOD_PRESSURE_CLEARED,

    /** 혈당이 범위 밖 */
    BLOOD_SUGAR_OUT_OF_RANGE,
}

/** 혈압 칸의 문제, 둘 다 범위 안이면 null, 둘 다 비었으면 저장한 혈압이 없을 때([isSaved]가 거짓)만 null */
public fun bloodPressureProblem(
    systolic: Int?,
    diastolic: Int?,
    isSaved: Boolean,
): VitalsInputProblem? =
    when {
        systolic == null && diastolic == null -> if (isSaved) VitalsInputProblem.BLOOD_PRESSURE_CLEARED else null
        systolic == null || diastolic == null -> VitalsInputProblem.BLOOD_PRESSURE_INCOMPLETE
        systolic !in VisitMemoLimits.SYSTOLIC_MIN..VisitMemoLimits.SYSTOLIC_MAX -> VitalsInputProblem.BLOOD_PRESSURE_OUT_OF_RANGE
        diastolic !in VisitMemoLimits.DIASTOLIC_MIN..VisitMemoLimits.DIASTOLIC_MAX -> VitalsInputProblem.BLOOD_PRESSURE_OUT_OF_RANGE
        else -> null
    }

/** 혈당 칸의 문제, 비었거나 범위 안이면 null */
public fun bloodSugarProblem(value: Int?): VitalsInputProblem? =
    if (value == null || value in VisitMemoLimits.BLOOD_SUGAR_MIN..VisitMemoLimits.BLOOD_SUGAR_MAX) {
        null
    } else {
        VitalsInputProblem.BLOOD_SUGAR_OUT_OF_RANGE
    }

/** 저장할 값으로 정리, 항목의 앞뒤 공백을 지우고 빈 항목은 저장하지 않음 */
public fun VisitMemo.normalized(): VisitMemo =
    copy(
        questions = questions.map { it.trim() }.filter { it.isNotEmpty() },
        notes = notes.map { it.copy(text = it.text.trim()) }.filter { it.text.isNotEmpty() },
    )

/** 질문 · 메모 · 수치를 하나라도 적었는지, 진료 카드가 메모 뒤 상태로 바뀌는 기준 (화면정의서 03-05 저장하기) */
public val VisitMemo.hasWrittenItems: Boolean
    get() = questions.isNotEmpty() || notes.isNotEmpty() || bloodPressure != null || bloodSugar != null
