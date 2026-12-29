package com.itdam.app.data.remote

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.map
import com.itdam.app.core.result.safeApiCall
import com.itdam.app.domain.model.DrugCandidate
import com.itdam.app.domain.repository.DrugSearchRepository
import com.itdam.app.domain.rule.DrugSearchLimits
import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** 서버에서 약 이름 검색 */
internal class RemoteDrugSearchRepository(
    private val client: HttpClient,
) : DrugSearchRepository {
    /** 검색어가 주소에 남지 않도록 본문으로 보냄 */
    override suspend fun searchDrugs(query: String): ApiResult<List<DrugCandidate>> =
        safeApiCall<List<DrugCandidateResponse>> {
            client.post(DRUG_SEARCH_PATH) { setBody(DrugSearchRequest(query = query, limit = DrugSearchLimits.MAX_CANDIDATES)) }
        }.map { candidates -> candidates.map { it.toCandidate() } }

    private companion object {
        const val DRUG_SEARCH_PATH = "drug-search"
    }
}

@Serializable
internal data class DrugSearchRequest(
    @SerialName("q") val query: String,
    val limit: Int,
)

@Serializable
internal data class DrugCandidateResponse(
    @SerialName("mfds_item_seq") val code: String,
    val name: String,
    @SerialName("image_url") val imageUrl: String? = null,
) {
    fun toCandidate(): DrugCandidate = DrugCandidate(code = code, name = name, imageUrl = imageUrl)
}
