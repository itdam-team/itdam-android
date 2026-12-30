package com.itdam.app.domain.model

import kotlinx.datetime.LocalDate

/** 복약 시간대, 화면정의서 02-01 데이터 표의 아침 / 점심 / 저녁 / 취침 전 / 필요할 때 */
public enum class MedicationTimeSlot {
    MORNING,
    LUNCH,
    DINNER,
    BEDTIME,

    /** 필요할 때 먹는 약만 든 묶음의 자리, 시간대 구역들 맨 아래에 묶음만 표시 */
    AS_NEEDED,
}

/** 약의 용법, 묶음 이름 옆 칩으로 표시, 여러 개면 적힌 순서(식전 · 식중 · 식후 · 식사무관)로 나열 */
public enum class MedicationTiming {
    BEFORE_MEAL,
    WITH_MEAL,
    AFTER_MEAL,
    ANY_TIME,
}

/**
 * 하루의 복약 체크, 02-01 홈 약 구역과 04-01 복약 기록이 같은 기록을 봄
 *
 * @param progress 그날의 복용 진행도, 달력의 고리에 사용
 * @param hasRegisteredMedication 등록한 약이 있는지, 그날 먹을 약이 없어도 참일 수 있음
 */
public data class DailyMedicationChecks(
    public val date: LocalDate,
    public val timeSlots: List<TimeSlotMedications>,
    public val progress: DailyMedicationProgress,
    public val hasRegisteredMedication: Boolean,
)

/** 한 시간대에 먹는 묶음들 */
public data class TimeSlotMedications(
    public val timeSlot: MedicationTimeSlot,
    public val bundles: List<ScheduledBundle>,
)

/**
 * 한 시간대에 먹는 묶음 하나와 그 시간대의 약들
 *
 * @param timings 그 시간대에 매일 먹는 약의 용법, 섞여 있으면 모두 담고 용법을 고르지 않은 약과 필요할 때 먹는 약은 뺌
 */
public data class ScheduledBundle(
    public val id: String,
    public val name: String,
    public val timings: List<MedicationTiming>,
    public val medications: List<ScheduledMedication>,
)

/** 그 시간대에 먹는 약 하나와 체크 여부 */
public data class ScheduledMedication(
    public val id: String,
    public val name: String,
    public val dose: String,
    public val isAsNeeded: Boolean,
    public val isChecked: Boolean,
)

/**
 * 체크를 저장할 약 하나의 자리, 날짜 · 시간대 · 묶음 · 약 단위
 *
 * @param timeSlot 먹는 시간대, 필요할 때 먹는 약은 하루에 하나만 체크해 어느 시간대에서 누르든 [MedicationTimeSlot.AS_NEEDED]
 */
public data class MedicationCheckKey(
    public val timeSlot: MedicationTimeSlot,
    public val bundleId: String,
    public val medicationId: String,
)

/** 동그라미나 체크 상자를 한 번 눌러 바꾸는 체크, [date]의 [keys]를 [checked]로 바꿈 */
public data class MedicationCheckChange(
    public val date: LocalDate,
    public val keys: List<MedicationCheckKey>,
    public val checked: Boolean,
)

/** 날짜별 복용 진행도, 그날 먹을 약 수와 체크한 약 수 (필요할 때 먹는 약은 뺌) */
public data class DailyMedicationProgress(
    public val date: LocalDate,
    public val plannedCount: Int,
    public val checkedCount: Int,
)
