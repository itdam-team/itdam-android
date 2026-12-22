package com.itdam.app.domain.rule

import com.itdam.app.domain.model.Medication
import com.itdam.app.domain.model.MedicationInput
import com.itdam.app.domain.model.MedicationStorage
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.MedicationTiming
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/**
 * 약 등록 칸의 최대 글자 수와 투약일수 범위
 * 임시 - 약 묶음 API 배포되면 교체, 지금 값은 API 명세 v0.3.1 `BundleInput` · `MedicationInput`
 */
public object MedicationLimits {
    /** 04-04 묶음 이름 */
    public const val BUNDLE_NAME_MAX_LENGTH: Int = 30

    /** 04-06 약 이름 */
    public const val NAME_MAX_LENGTH: Int = 100

    /** 04-06 투약량 */
    public const val DOSE_MAX_LENGTH: Int = 30

    /** 04-06 주의사항 글자 */
    public const val CAUTION_MAX_LENGTH: Int = 300

    /** 04-06 투약일수 */
    public const val MIN_DAYS: Int = 1
    public const val MAX_DAYS: Int = 365
}

/**
 * 04-06 시트에 적는 중인 약
 * 필요할 때 먹는 약이나 계속 먹는 약으로 바꿔 투약일수가 꺼져도 적어 둔 [days]는 남겨, 되돌리면 그대로 살림
 */
public data class MedicationDraft(
    public val name: String = "",
    public val dose: String = "",
    public val timeSlots: Set<MedicationTimeSlot> = emptySet(),
    public val timing: MedicationTiming? = null,
    public val days: Int? = null,
    public val isContinuous: Boolean = false,
    public val storage: MedicationStorage? = null,
    public val caution: String = "",
    public val id: String? = null,
) {
    /** [필요할 때]를 골랐는지 */
    public val isAsNeeded: Boolean
        get() = MedicationTimeSlot.AS_NEEDED in timeSlots

    /** [계속 먹어요]를 누를 수 있는지, 필요할 때 먹는 약은 끝나는 날을 두지 않아 꺼짐 */
    public val isContinuousEnabled: Boolean
        get() = !isAsNeeded

    /** 투약일수 칸에 적을 수 있는지 */
    public val isDaysEnabled: Boolean
        get() = !isAsNeeded && !isContinuous

    /** 저장할 투약일수, 칸이 꺼져 있으면 null */
    private val effectiveDays: Int?
        get() = if (isDaysEnabled) days else null

    /** [약 등록하기] · [약 수정하기]를 누를 수 있는지, 약 이름 · 투약량 · 시간대와 투약일수(또는 계속 · 필요할 때)를 채워야 함 */
    public val isComplete: Boolean
        get() =
            name.isNotBlank() &&
                dose.isNotBlank() &&
                timeSlots.isNotEmpty() &&
                (!isDaysEnabled || isValidMedicationDays(days))

    /** 시간대 칩을 누름, [필요할 때]와 다른 시간대는 함께 고를 수 없어 나중에 누른 쪽만 남김 */
    public fun toggleTimeSlot(slot: MedicationTimeSlot): MedicationDraft =
        copy(
            timeSlots =
                when {
                    slot in timeSlots -> timeSlots - slot
                    slot == MedicationTimeSlot.AS_NEEDED -> setOf(slot)
                    else -> timeSlots - MedicationTimeSlot.AS_NEEDED + slot
                },
        )

    /** 용법 칩을 누름, 고른 칩을 다시 누르면 풀림 */
    public fun toggleTiming(timing: MedicationTiming): MedicationDraft = copy(timing = timing.takeIf { it != this.timing })

    /** 주의사항 칩을 누름, 고른 칩을 다시 누르면 풀림 */
    public fun toggleStorage(storage: MedicationStorage): MedicationDraft = copy(storage = storage.takeIf { it != this.storage })

    /** 투약일수 아래에 보여 줄 끝나는 날, 투약일수를 알맞게 적었을 때만 */
    public fun endDate(startDate: LocalDate): LocalDate? =
        effectiveDays?.takeIf { isValidMedicationDays(it) }?.let { medicationEndDate(startDate, it) }

    /** 저장할 값으로 정리, 앞뒤 공백을 지우고 빈 주의사항은 null, 꺼진 투약일수는 넣지 않음 */
    public fun toInput(): MedicationInput =
        MedicationInput(
            name = name.trim(),
            dose = dose.trim(),
            timeSlots = timeSlots,
            timing = timing,
            days = effectiveDays,
            storage = storage,
            caution = caution.trim().ifEmpty { null },
            id = id,
        )
}

/** 저장된 약을 고칠 때 쓸 값, id를 남겨 같은 약으로 저장 */
public fun Medication.toInput(): MedicationInput =
    MedicationInput(
        name = name,
        dose = dose,
        timeSlots = timeSlots,
        timing = timing,
        days = days,
        storage = storage,
        caution = caution,
        id = id,
    )

/** 목록에 있는 약을 04-06 시트에서 고칠 때 채워 넣을 값 */
public fun MedicationInput.toDraft(): MedicationDraft =
    MedicationDraft(
        name = name,
        dose = dose,
        timeSlots = timeSlots,
        timing = timing,
        days = days,
        isContinuous = days == null && !isAsNeeded,
        storage = storage,
        caution = caution.orEmpty(),
        id = id,
    )

/** 투약일수로 쓸 수 있는 값인지 */
public fun isValidMedicationDays(days: Int?): Boolean = days != null && days in MedicationLimits.MIN_DAYS..MedicationLimits.MAX_DAYS

/** 끝나는 날, 먹기 시작한 날을 하루째로 셈 (11월 20일부터 7일분이면 11월 26일) */
public fun medicationEndDate(
    startDate: LocalDate,
    days: Int,
): LocalDate = startDate.plus(days - 1, DateTimeUnit.DAY)
