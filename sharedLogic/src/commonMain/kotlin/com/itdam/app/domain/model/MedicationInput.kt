package com.itdam.app.domain.model

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

/** 저장할 약 묶음, 04-05에서 모은 값을 한 번에 저장 */
@Serializable
public data class MedicationBundleInput(
    public val name: String,
    public val startDate: LocalDate,
    public val isNotificationEnabled: Boolean,
    public val medications: List<MedicationInput>,
)

/**
 * 저장할 약 하나, 칸의 뜻은 [Medication]과 같음
 *
 * @param imageUrl 저장하기 전에 목록에 보여 줄 사진 주소, 서버는 [drugCode]로 사진을 직접 찾아 저장하므로 보내지 않음
 * @param id 이미 저장된 약이면 그 약의 id, 새로 넣은 약이면 null
 */
@Serializable
public data class MedicationInput(
    public val name: String,
    public val dose: String,
    public val timeSlots: Set<MedicationTimeSlot>,
    public val timing: MedicationTiming? = null,
    public val days: Int? = null,
    public val storage: MedicationStorage? = null,
    public val caution: String? = null,
    public val drugCode: String? = null,
    public val imageUrl: String? = null,
    public val id: String? = null,
) {
    /** 필요할 때 먹는 약인지 */
    public val isAsNeeded: Boolean
        get() = MedicationTimeSlot.AS_NEEDED in timeSlots

    /** 하루 횟수, 시간대 수와 같고 필요할 때 먹는 약은 null */
    public val timesPerDay: Int?
        get() = if (isAsNeeded) null else timeSlots.size
}
