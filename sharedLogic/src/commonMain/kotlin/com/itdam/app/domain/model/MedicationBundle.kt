package com.itdam.app.domain.model

/**
 * 약봉투 하나로 등록한 약 묶음, 01-12 지금 먹는 약에서 쓰는 칸만 둠
 * 04 복약 · 약 등록 화면(#10)에서 먹기 시작한 날 · 시간대 · 용법 등을 더함
 */
public data class MedicationBundle(
    public val id: String,
    public val name: String,
    public val isNotificationEnabled: Boolean,
    public val medications: List<Medication>,
)

/** 묶음에 든 약 하나, 투약일수가 null이면 계속 먹는 약 */
public data class Medication(
    public val name: String,
    public val dose: String,
    public val timesPerDay: Int,
    public val days: Int?,
)
