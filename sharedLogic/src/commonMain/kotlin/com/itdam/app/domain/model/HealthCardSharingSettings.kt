package com.itdam.app.domain.model

import kotlinx.datetime.LocalDate
import kotlin.time.Duration

/**
 * 05-03 건강 카드 공개 설정
 *
 * @param consentedOn 의료진 열람에 동의한 날, 동의 전이면 null
 * @param visibleItems QR로 보여 줄 항목
 * @param linkValidFor QR 유효 시간, 발급 뒤 이 안에 찍어야 함
 * @param viewableFor 찍어서 연 웹 레포트가 처음 연 때부터 열려 있는 시간, 서버가 알려 주지 않으면 null이고 화면에 표시하지 않음
 */
public data class HealthCardSharingSettings(
    public val consentedOn: LocalDate?,
    public val visibleItems: Set<HealthCardSharingItem>,
    public val linkValidFor: Duration,
    public val viewableFor: Duration?,
)

/** QR로 보여 줄지 고르는 항목, 05-03 화면에 놓이는 순서 */
public enum class HealthCardSharingItem {
    /** 혈액형 */
    BLOOD_TYPE,

    /** 먹는 약 */
    MEDICATIONS,

    /** 약 반응 */
    DRUG_REACTIONS,

    /** 진단받은 병 */
    DISEASES,

    /** 수술 · 입원 · 몸속 기구 */
    MEDICAL_HISTORY,
}
