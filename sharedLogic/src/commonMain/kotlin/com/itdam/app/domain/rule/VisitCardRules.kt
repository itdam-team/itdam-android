package com.itdam.app.domain.rule

import com.itdam.app.domain.model.VisitCard
import com.itdam.app.domain.model.VisitCardStatus
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.daysUntil

/** 진료 날짜까지 남은 날 수, 진료 당일은 0 */
public fun VisitCard.daysLeft(today: LocalDate): Int = today.daysUntil(date)

/** 가까운 진료부터 놓는 순서, 같은 날은 시각 순이고 시각이 없는 진료는 그날 맨 뒤 */
public val VisitCardOrder: Comparator<VisitCard> =
    compareBy<VisitCard> { it.date }.thenBy(nullsLast<LocalTime>()) { it.time }

/** 02-01 진료 캐러셀 위 제목, 가장 가까운 진료 기준 */
public sealed interface VisitHeadline {
    /** 「다음 진료까지 n일 남았어요」 */
    public data class DaysLeft(
        public val days: Int,
    ) : VisitHeadline

    /** 「오늘 진료가 있어요」 */
    public data object Today : VisitHeadline

    /** 「예정된 진료가 없어요」 */
    public data object NoVisit : VisitHeadline
}

/** 오늘과 앞으로의 진료 가운데 가장 가까운 진료로 제목을 정함, 지난 진료는 셈하지 않음 */
public fun visitHeadline(
    cards: List<VisitCard>,
    today: LocalDate,
): VisitHeadline {
    val nearestDays = cards.map { it.daysLeft(today) }.filter { it >= 0 }.minOrNull()
    return when (nearestDays) {
        null -> VisitHeadline.NoVisit
        0 -> VisitHeadline.Today
        else -> VisitHeadline.DaysLeft(nearestDays)
    }
}

/** 진료 카드의 버튼 */
public enum class VisitCardAction {
    /** [진료 준비 메모 작성] */
    WRITE_PREP_MEMO,

    /** [메모 추가] */
    ADD_MEMO,

    /** [진료 시작] */
    START_VISIT,

    /** [진료 요약 작성] */
    WRITE_SUMMARY,

    /** [진료 요약 보기], 요약을 저장한 지난 진료 */
    VIEW_SUMMARY,
}

/** 진료 카드 상태에 따라 놓을 버튼, 왼쪽부터 순서대로, 지난 진료는 요약 저장 여부에 따라 하나 */
public val VisitCard.actions: List<VisitCardAction>
    get() =
        when (status) {
            VisitCardStatus.BEFORE_MEMO -> {
                listOf(VisitCardAction.WRITE_PREP_MEMO)
            }

            VisitCardStatus.AFTER_MEMO -> {
                listOf(VisitCardAction.ADD_MEMO)
            }

            VisitCardStatus.VISIT_DAY -> {
                listOf(VisitCardAction.ADD_MEMO, VisitCardAction.START_VISIT)
            }

            VisitCardStatus.VISIT_STARTED -> {
                listOf(VisitCardAction.ADD_MEMO, VisitCardAction.WRITE_SUMMARY)
            }

            VisitCardStatus.COMPLETED -> {
                listOf(if (hasSummary) VisitCardAction.VIEW_SUMMARY else VisitCardAction.WRITE_SUMMARY)
            }
        }
