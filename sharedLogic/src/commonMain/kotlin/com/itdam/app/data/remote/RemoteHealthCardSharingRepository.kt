package com.itdam.app.data.remote

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.map
import com.itdam.app.core.result.safeApiCall
import com.itdam.app.domain.model.HealthCardSharingItem
import com.itdam.app.domain.model.HealthCardSharingSettings
import com.itdam.app.domain.repository.HealthCardSharingRepository
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody

/** 서버에 의료진 열람 동의와 QR로 보여 줄 항목 저장 · 조회 */
internal class RemoteHealthCardSharingRepository(
    private val client: HttpClient,
) : HealthCardSharingRepository {
    override suspend fun getSharingSettings(): ApiResult<HealthCardSharingSettings> =
        safeApiCall<ShareSettingsResponse> { client.get(SHARE_SETTINGS_PATH) }.map { it.toSettings() }

    override suspend fun saveVisibleItems(items: Set<HealthCardSharingItem>): ApiResult<Unit> =
        safeApiCall<Unit> { client.put(SHARE_SETTINGS_PATH) { setBody(items.toDto()) } }

    /** 열람 동의 저장, 서버는 현재 문서의 버전만 받아 동의할 때마다 버전을 조회 */
    override suspend fun agreeToDoctorView(): ApiResult<Unit> {
        val documents = safeApiCall<List<ConsentDocResponse>> { client.get(CONSENT_DOCS_PATH) }
        if (documents !is ApiResult.Success) return documents.map { }
        val version =
            documents.data.firstOrNull { it.type == DOCTOR_VIEW }?.version
                ?: return ApiResult.UnknownError(IllegalStateException(NO_DOCUMENT_MESSAGE))
        val request = ConsentsRequest(items = listOf(ConsentItem(type = DOCTOR_VIEW, docVersion = version)))
        return safeApiCall<Unit> { client.post(CONSENTS_PATH) { setBody(request) } }
    }

    override suspend fun withdrawDoctorViewConsent(): ApiResult<Unit> = safeApiCall<Unit> { client.delete("$CONSENTS_PATH/$DOCTOR_VIEW") }

    private companion object {
        const val SHARE_SETTINGS_PATH = "share-settings"
        const val CONSENT_DOCS_PATH = "consent-docs"
        const val CONSENTS_PATH = "me/consents"
        const val DOCTOR_VIEW = "DOCTOR_VIEW"
        const val NO_DOCUMENT_MESSAGE = "의료진 열람 동의 문서 없음"
    }
}
