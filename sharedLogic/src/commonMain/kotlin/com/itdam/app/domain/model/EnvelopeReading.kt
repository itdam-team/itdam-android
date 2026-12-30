package com.itdam.app.domain.model

import kotlinx.datetime.LocalDate

/**
 * 약봉투 사진에서 읽은 내용
 *
 * @param dispensingDate 조제일자, 읽지 못했으면 null
 */
public data class EnvelopeReading(
    public val dispensingDate: LocalDate?,
    public val medications: List<ReadMedication>,
)

/**
 * 약봉투에서 읽은 약 하나, 읽지 못한 칸은 추측해 채우지 않고 비운 채 [needsCheck]에 적음
 *
 * @param isContinuous 끝나는 날 없이 계속 먹는 약으로 읽었는지
 * @param timingText 약봉투에 적힌 복용 시점 글자 그대로 (예: 저녁식사와 함께), 없으면 null
 */
public data class ReadMedication(
    public val name: String?,
    public val dose: String?,
    public val timeSlots: Set<MedicationTimeSlot> = emptySet(),
    public val timing: MedicationTiming? = null,
    public val days: Int? = null,
    public val isContinuous: Boolean = false,
    public val storage: MedicationStorage? = null,
    public val caution: String? = null,
    public val needsCheck: Set<MedicationField> = emptySet(),
    public val timingText: String? = null,
)

/** 약봉투에서 읽지 못해 확인이 필요할 수 있는 칸 */
public enum class MedicationField {
    /** 약 이름 */
    NAME,

    /** 투약량 */
    DOSE,

    /** 언제 먹나요 */
    TIME_SLOTS,

    /** 용법 */
    TIMING,

    /** 투약일수 */
    DAYS,
}
