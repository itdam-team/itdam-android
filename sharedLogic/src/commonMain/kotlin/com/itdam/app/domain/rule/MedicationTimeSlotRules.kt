package com.itdam.app.domain.rule

import com.itdam.app.domain.model.MedicationTimeSlot
import kotlinx.datetime.LocalTime

/** 시간대마다 복약 알림을 보내는 시각, 이른 순서 (화면정의서 06-03), 필요할 때 먹는 약은 알림이 없어 뺌 */
internal val MedicationReminderTimes: Map<MedicationTimeSlot, LocalTime> =
    mapOf(
        MedicationTimeSlot.MORNING to LocalTime(hour = 8, minute = 0),
        MedicationTimeSlot.LUNCH to LocalTime(hour = 12, minute = 30),
        MedicationTimeSlot.DINNER to LocalTime(hour = 18, minute = 30),
        MedicationTimeSlot.BEDTIME to LocalTime(hour = 22, minute = 0),
    )

/** [time]에 챙길 시간대, 복약 알림 시각이 되면 그 시간대로 넘어가고 자정부터 점심 알림 전까지는 아침 */
public fun medicationTimeSlotAt(time: LocalTime): MedicationTimeSlot =
    MedicationReminderTimes.entries.lastOrNull { (_, reminderTime) -> time >= reminderTime }?.key ?: MedicationTimeSlot.MORNING
