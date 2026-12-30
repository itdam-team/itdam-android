package com.itdam.app.domain.model

import kotlinx.datetime.LocalDate

/**
 * 05-01 건강 카드 내용
 *
 * @param diseases 진단받은 병 이름
 * @param drugReactions 반응이 있던 약 이름, 같은 이름은 하나로 합치고 증상은 웹 레포트에만 있어 담지 않음
 * @param unnamedDrugReactionCount 약 이름 없이 적은 약 반응 기록 수
 * @param medicalHistory 수술 · 입원 · 몸속 기구
 * @param medications 지금 먹는 약 이름, 끝난 약은 뺌
 * @param lastModifiedOn 본인이 마지막으로 고친 날
 * @param visibleItems 05-03에서 QR로 보여 주도록 켠 항목, 나머지 구역에는 "비공개" 표시
 */
public data class HealthCard(
    public val basicInfo: BasicInfo,
    public val diseases: HealthCardSection<String>,
    public val drugReactions: HealthCardSection<String>,
    public val unnamedDrugReactionCount: Int,
    public val medicalHistory: HealthCardSection<MedicalHistoryItem>,
    public val medications: HealthCardSection<String>,
    public val lastModifiedOn: LocalDate,
    public val visibleItems: Set<HealthCardSharingItem>,
)

/** 건강 카드의 한 구역, [HealthCardEntryState.ENTERED]가 아니면 [items]는 비어 있음 */
public data class HealthCardSection<T>(
    public val state: HealthCardEntryState,
    public val items: List<T> = emptyList(),
)

/** 건강 카드 구역의 입력 상태, 건너뛰거나 답하지 않은 것을 없음으로 바꾸지 않고 구분 */
public enum class HealthCardEntryState {
    /** 적은 내용이 있음 */
    ENTERED,

    /** 없다고 답함 */
    NONE,

    /** 건너뛰었거나 답하지 않음 */
    NOT_ENTERED,
}

/** 수술 · 입원 · 몸속 기구 기록 하나, [name]은 수술 이름 · 입원 이유 · 기구 종류를 적은 그대로 */
public data class MedicalHistoryItem(
    public val name: String,
    public val period: RecordPeriod?,
)
