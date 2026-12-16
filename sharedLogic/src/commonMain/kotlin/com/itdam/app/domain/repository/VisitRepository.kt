package com.itdam.app.domain.repository

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.VisitCard
import kotlinx.datetime.LocalDate

/** 홈에 보여 줄 진료 조회 */
public interface VisitRepository {
    /** 다가오는 진료 카드 목록 조회, 가까운 진료부터 */
    public suspend fun getUpcomingVisitCards(): ApiResult<List<VisitCard>>

    /** [from]부터 [to]까지(둘 다 포함) 가운데 진료가 있는 날짜 조회 */
    public suspend fun getVisitDays(
        from: LocalDate,
        to: LocalDate,
    ): ApiResult<Set<LocalDate>>
}
