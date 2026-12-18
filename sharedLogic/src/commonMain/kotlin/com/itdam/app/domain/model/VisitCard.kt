package com.itdam.app.domain.model

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * 진료 카드 하나, 02-01 홈 캐러셀과 03-01 진료 전체보기에서 씀
 *
 * @param time 방문 시간, 일정에 시각을 고르지 않았으면 null
 * @param hasSummary 진료 요약을 저장했는지, 지난 진료의 [진료 요약 보기] · [진료 요약 작성]을 가름
 */
public data class VisitCard(
    public val id: String,
    public val date: LocalDate,
    public val time: LocalTime? = null,
    public val hospitalName: String,
    public val status: VisitCardStatus,
    public val hasSummary: Boolean = false,
)

/** 진료 카드의 상태, 화면정의서 02-01 데이터 표의 메모 전 / 메모 뒤 / 당일 / 진료 시작함과 03-01의 진료 완료 */
public enum class VisitCardStatus {
    /** 진료 전이고 진료 준비 메모를 적기 전 */
    BEFORE_MEMO,

    /** 진료 전이고 메모를 적은 뒤 */
    AFTER_MEMO,

    /** 진료 날짜의 0시부터 그날 내내, [진료 시작]을 누르기 전 */
    VISIT_DAY,

    /** 진료 당일 [진료 시작]을 누른 뒤 */
    VISIT_STARTED,

    /** 진료 날짜가 지난 진료, 03-01의 지난 진료 카드 */
    COMPLETED,
}
