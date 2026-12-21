package com.itdam.app.feature.visit

import com.itdam.app.domain.model.VisitCard
import kotlinx.datetime.LocalDate

/**
 * 03-04 진료 선택 화면 상태
 *
 * @param visits 고를 수 있는 진료, 오늘 진료부터 가까운 순이고 불러오기 전이면 null
 */
internal data class VisitSelectUiState(
    val today: LocalDate,
    val visits: List<VisitCard>? = null,
    val isLoadFailed: Boolean = false,
)
