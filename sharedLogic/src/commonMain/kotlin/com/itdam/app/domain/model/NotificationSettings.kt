package com.itdam.app.domain.model

import kotlinx.datetime.LocalTime

/**
 * 06-03 알림 설정, 가입 직후에는 두 알림 모두 켜짐
 *
 * @param isMedicationEnabled 끄면 묶음마다 고른 알림 여부와 상관없이 복약 알림을 보내지 않음
 * @param isVisitEnabled 진료 당일 아침에 한 번 보내는 알림
 * @param medicationTimes 시간대별 복약 알림 시각, 사용자가 바꾸지 않는 값
 */
public data class NotificationSettings(
    public val isMedicationEnabled: Boolean,
    public val isVisitEnabled: Boolean,
    public val medicationTimes: Map<MedicationTimeSlot, LocalTime>,
)
