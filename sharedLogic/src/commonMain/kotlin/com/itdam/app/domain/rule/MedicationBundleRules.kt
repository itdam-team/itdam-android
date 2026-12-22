package com.itdam.app.domain.rule

import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationInput
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.MedicationTiming

/** 04-05 [저장하기]를 누를 수 없는 이유 */
public enum class MedicationBundleSaveBlock {
    /** 묶음 이름이 비어 있음, 고치는 상태에서 이름을 지웠을 때 */
    NO_NAME,

    /** 목록에 약이 하나도 없음 */
    NO_MEDICATION,

    /** 약봉투 사진에서 읽지 못한 칸을 아직 확인하지 않은 약이 있음 */
    NEEDS_CHECK,

    /** 복약 알림을 받을지 고르지 않음 */
    NOTIFICATION_NOT_ANSWERED,
}

/** 04-05 복약 알림 질문을 보일지, 필요할 때 먹는 약만 든 묶음은 알림을 보내지 않아 묻지 않음 */
public fun asksMedicationNotification(medications: List<MedicationInput>): Boolean =
    medications.isEmpty() || medications.any { !it.isAsNeeded }

/** 04-05 [저장하기]를 누를 수 없는 이유, 누를 수 있으면 null, [hasUnchecked]는 확인이 필요한 약이 남았는지 */
public fun medicationBundleSaveBlock(
    bundleName: String,
    medications: List<MedicationInput>,
    isNotificationEnabled: Boolean?,
    hasUnchecked: Boolean = false,
): MedicationBundleSaveBlock? =
    when {
        bundleName.isBlank() -> MedicationBundleSaveBlock.NO_NAME
        medications.isEmpty() -> MedicationBundleSaveBlock.NO_MEDICATION
        hasUnchecked -> MedicationBundleSaveBlock.NEEDS_CHECK
        asksMedicationNotification(medications) && isNotificationEnabled == null -> MedicationBundleSaveBlock.NOTIFICATION_NOT_ANSWERED
        else -> null
    }

/**
 * 약봉투 카드에 보여 줄 묶음 요약
 *
 * @param timesPerDay 하루 횟수, 약마다 다르거나 필요할 때 먹는 약이 섞여 있으면 null
 * @param days 투약일수, 약마다 다르거나 계속 먹는 약이 섞여 있으면 null
 * @param timings 든 약의 용법을 겹치지 않게 모두
 * @param timeSlots 든 약의 시간대를 겹치지 않게 모두, 아침부터 순서대로
 */
public data class MedicationBundleSummary(
    public val timesPerDay: Int?,
    public val days: Int?,
    public val timings: List<MedicationTiming>,
    public val timeSlots: List<MedicationTimeSlot>,
)

/** 약마다 다른 값을 한 줄로 줄인 요약, 어느 약에도 틀린 값이 나오지 않도록 모두 같은 값만 남김 */
public val MedicationBundle.summary: MedicationBundleSummary
    get() =
        MedicationBundleSummary(
            timesPerDay = medications.map { it.timesPerDay }.distinct().singleOrNull(),
            days = medications.map { it.days }.distinct().singleOrNull(),
            timings = medications.mapNotNull { it.timing }.distinct().sorted(),
            timeSlots = medications.flatMap { it.timeSlots }.distinct().sorted(),
        )
