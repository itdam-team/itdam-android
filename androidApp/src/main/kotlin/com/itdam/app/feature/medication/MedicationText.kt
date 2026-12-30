package com.itdam.app.feature.medication

import com.itdam.app.domain.model.MedicationStorage
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.MedicationTiming

/** 시간대 이름 */
internal fun MedicationTimeSlot.text(): String =
    when (this) {
        MedicationTimeSlot.MORNING -> MORNING_TEXT
        MedicationTimeSlot.LUNCH -> LUNCH_TEXT
        MedicationTimeSlot.DINNER -> DINNER_TEXT
        MedicationTimeSlot.BEDTIME -> BEDTIME_TEXT
        MedicationTimeSlot.AS_NEEDED -> AS_NEEDED_TEXT
    }

/** 용법 이름 */
internal fun MedicationTiming.text(): String =
    when (this) {
        MedicationTiming.BEFORE_MEAL -> BEFORE_MEAL_TEXT
        MedicationTiming.AFTER_MEAL -> AFTER_MEAL_TEXT
        MedicationTiming.WITH_MEAL -> WITH_MEAL_TEXT
        MedicationTiming.ANY_TIME -> ANY_TIME_TEXT
    }

/** 주의사항 칩 이름 */
internal fun MedicationStorage.text(): String =
    when (this) {
        MedicationStorage.ROOM_TEMPERATURE -> ROOM_TEMPERATURE_TEXT
        MedicationStorage.ROOM_TEMPERATURE_LIGHT_PROTECTED -> LIGHT_PROTECTED_TEXT
    }

private const val MORNING_TEXT = "아침"
private const val LUNCH_TEXT = "점심"
private const val DINNER_TEXT = "저녁"
private const val BEDTIME_TEXT = "취침 전"
private const val AS_NEEDED_TEXT = "필요할 때"
private const val BEFORE_MEAL_TEXT = "식전"
private const val AFTER_MEAL_TEXT = "식후"
private const val WITH_MEAL_TEXT = "식중"
private const val ANY_TIME_TEXT = "식사무관"
private const val ROOM_TEMPERATURE_TEXT = "실온보관"
private const val LIGHT_PROTECTED_TEXT = "차광실온보관"

/** 04-02의 끝난 약 제목과 칩, 01-12 카드에서 든 약이 모두 끝난 약봉투의 칩 */
internal const val ENDED_TEXT = "끝난 약"

/** 04-04와 04-05 고치는 상태의 묶음 이름 칸 */
internal const val BUNDLE_NAME_LABEL = "무슨 약인가요?"
internal const val BUNDLE_NAME_PLACEHOLDER = "예) 감기약, 혈압약"
