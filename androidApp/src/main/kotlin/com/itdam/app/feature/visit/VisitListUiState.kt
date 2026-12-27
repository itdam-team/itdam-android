package com.itdam.app.feature.visit

import com.itdam.app.domain.model.VisitCard
import com.itdam.app.domain.rule.VisitListResult
import com.itdam.app.domain.rule.VisitListTab
import com.itdam.app.domain.rule.VisitPeriod
import com.itdam.app.domain.rule.visitList
import kotlinx.datetime.LocalDate

/**
 * 03-01 진료 전체보기 화면 상태, 기간 선택 시트도 이 화면의 상태로 둠
 *
 * @param cards 다가오는 진료와 지난 진료, 불러오기 전이면 null
 */
internal data class VisitListUiState(
    val today: LocalDate,
    val cards: List<VisitCard>? = null,
    val period: VisitPeriod = VisitPeriod.ALL,
    val tab: VisitListTab = VisitListTab.ALL,
    val isLoading: Boolean = true,
    val isLoadFailed: Boolean = false,
    val isPeriodSheetOpen: Boolean = false,
) {
    /** 기간과 탭을 적용해 보여 줄 진료와 탭 칩 건수 */
    val result: VisitListResult
        get() = visitList(cards = cards.orEmpty(), period = period, tab = tab, today = today)
}
