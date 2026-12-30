package com.itdam.app.data.fake

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.DrugCandidate
import com.itdam.app.domain.repository.DrugSearchRepository

/** mock 저장소를 쓸 때의 약 이름 검색, 가상 약 이름에서 찾고 약 사진은 없음 */
public class FakeDrugSearchRepository : DrugSearchRepository {
    override suspend fun searchDrugs(query: String): ApiResult<List<DrugCandidate>> =
        ApiResult.Success(sampleDrugs.filter { query in it.name })
}

private val sampleDrugs =
    listOf(
        "가상약A정",
        "가상약A정100밀리그램",
        "가상약B정",
        "가상약C정",
        "가상약D정",
        "가상약E캡슐",
        "가상약F시럽",
        "예시진통정",
        "예시해열정",
    ).mapIndexed { index, name -> DrugCandidate(code = "mock-$index", name = name, imageUrl = null) }
