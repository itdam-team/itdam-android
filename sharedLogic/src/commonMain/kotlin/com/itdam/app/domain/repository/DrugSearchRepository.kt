package com.itdam.app.domain.repository

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.DrugCandidate

/** 04-06 약 이름 검색 */
public interface DrugSearchRepository {
    /** [query]가 이름에 든 약 후보 조회, 검색어는 어떤 약을 먹는지 알 수 있는 값이라 로그에 남기지 않음 */
    public suspend fun searchDrugs(query: String): ApiResult<List<DrugCandidate>>
}
