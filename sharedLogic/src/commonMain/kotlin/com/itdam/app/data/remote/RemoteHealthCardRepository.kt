package com.itdam.app.data.remote

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.map
import com.itdam.app.core.result.safeApiCall
import com.itdam.app.domain.model.HealthCard
import com.itdam.app.domain.repository.HealthCardRepository
import io.ktor.client.HttpClient
import io.ktor.client.request.get

/** 서버에서 건강 카드 내용 조회 */
internal class RemoteHealthCardRepository(
    private val client: HttpClient,
) : HealthCardRepository {
    override suspend fun getHealthCard(): ApiResult<HealthCard> =
        safeApiCall<HealthCardResponse> { client.get(HEALTH_CARD_PATH) }.map { it.toHealthCard() }

    private companion object {
        const val HEALTH_CARD_PATH = "health-card"
    }
}
