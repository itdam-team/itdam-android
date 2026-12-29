package com.itdam.app.domain.model

import kotlinx.datetime.LocalDate

/**
 * 약봉투 하나로 등록한 약 묶음
 *
 * @param startDate 먹기 시작한 날, 약마다 끝나는 날을 이 날부터 셈
 */
public data class MedicationBundle(
    public val id: String,
    public val name: String,
    public val startDate: LocalDate,
    public val isNotificationEnabled: Boolean,
    public val medications: List<Medication>,
)

/**
 * 묶음에 든 약 하나
 *
 * @param dose 한 번에 먹는 양, 적은 글자 그대로 (예: 1정)
 * @param timeSlots 먹는 시간대, 필요할 때 먹는 약은 [MedicationTimeSlot.AS_NEEDED] 하나만
 * @param timing 용법, 고르지 않았으면 null
 * @param days 투약일수, 계속 먹는 약과 필요할 때 먹는 약은 null
 * @param storage 주의사항 칩, 고르지 않았으면 null
 * @param caution 주의사항 글자, 적은 문장 그대로
 * @param drugCode 이름 검색에서 고른 약의 번호, 직접 적은 이름이면 null
 * @param imageUrl 고른 약의 사진 주소, 없으면 null이고 기본 알약 아이콘 표시
 */
public data class Medication(
    public val id: String,
    public val name: String,
    public val dose: String,
    public val timeSlots: Set<MedicationTimeSlot>,
    public val timing: MedicationTiming? = null,
    public val days: Int? = null,
    public val storage: MedicationStorage? = null,
    public val caution: String? = null,
    public val drugCode: String? = null,
    public val imageUrl: String? = null,
) {
    /** 필요할 때 먹는 약인지 */
    public val isAsNeeded: Boolean
        get() = MedicationTimeSlot.AS_NEEDED in timeSlots

    /** 하루 횟수, 시간대 수와 같고 필요할 때 먹는 약은 null */
    public val timesPerDay: Int?
        get() = if (isAsNeeded) null else timeSlots.size
}

/** 04-06 주의사항 칩, 약을 두는 곳 */
public enum class MedicationStorage {
    /** 실온보관 */
    ROOM_TEMPERATURE,

    /** 차광실온보관 */
    ROOM_TEMPERATURE_LIGHT_PROTECTED,
}
