package com.itdam.app.data.remote

import com.itdam.app.core.error.ApiError
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.map
import com.itdam.app.core.result.safeApiCall
import com.itdam.app.domain.model.BasicInfo
import com.itdam.app.domain.model.ConsentDocument
import com.itdam.app.domain.model.ConsentSaveResult
import com.itdam.app.domain.model.ServiceConsent
import com.itdam.app.domain.repository.SignupRepository
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody

/** 서버에 가입 동의와 기본 정보 저장 · 조회 */
internal class RemoteSignupRepository(
    private val client: HttpClient,
) : SignupRepository {
    override suspend fun getConsentDocuments(): ApiResult<List<ConsentDocument>> =
        safeApiCall<List<ConsentDocResponse>> { client.get(CONSENT_DOCS_PATH) }
            .map { docs -> docs.mapNotNull { it.toConsentDocument() } }

    override suspend fun saveConsent(
        consent: ServiceConsent,
        documents: List<ConsentDocument>,
    ): ApiResult<ConsentSaveResult> {
        val result = safeApiCall<Unit> { client.post(CONSENTS_PATH) { setBody(consent.toRequest(documents)) } }
        return if (result is ApiResult.ServerError && result.error.isDocumentChanged) {
            ApiResult.Success(ConsentSaveResult.DOCUMENTS_CHANGED)
        } else {
            result.map { ConsentSaveResult.SAVED }
        }
    }

    override suspend fun saveBasicInfo(info: BasicInfo): ApiResult<Unit> =
        safeApiCall<Unit> { client.put(PROFILE_PATH) { setBody(info.toDto()) } }

    override suspend fun getBasicInfo(): ApiResult<BasicInfo?> =
        safeApiCall<MyProfileResponse> { client.get(ME_PATH) }.map { it.profile?.toBasicInfo() }

    /** 보낸 문서 버전이 서버의 현재 버전이 아니라 거절됐는지 */
    private val ApiError.isDocumentChanged: Boolean
        get() = code == VALIDATION_FAILED && NOT_CURRENT_VERSION in fields.values

    private companion object {
        const val CONSENT_DOCS_PATH = "consent-docs"
        const val CONSENTS_PATH = "me/consents"
        const val PROFILE_PATH = "me/profile"
        const val ME_PATH = "me"
        const val VALIDATION_FAILED = "VALIDATION_FAILED"
        const val NOT_CURRENT_VERSION = "not_current"
    }
}
