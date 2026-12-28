package com.itdam.app.data.remote

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.map
import com.itdam.app.core.result.safeApiCall
import com.itdam.app.domain.model.ShareLinkIssue
import com.itdam.app.domain.repository.ShareLinkRepository
import io.ktor.client.HttpClient
import io.ktor.client.request.post

/** 서버에서 QR 열람 링크 발급 */
internal class RemoteShareLinkRepository(
    private val client: HttpClient,
) : ShareLinkRepository {
    /** 열람 링크 발급, 동의가 없거나 보여 줄 항목이 없어 거절되면 실패가 아니라 그 안내로 돌려줌 */
    override suspend fun issueShareLink(): ApiResult<ShareLinkIssue> {
        val result = safeApiCall<ShareLinkResponse> { client.post(SHARE_LINKS_PATH) }
        val rejection =
            when ((result as? ApiResult.ServerError)?.error?.code) {
                CONSENT_REQUIRED -> ShareLinkIssue.ConsentRequired
                NO_VISIBLE_ITEMS -> ShareLinkIssue.NoVisibleItems
                else -> null
            }
        return if (rejection != null) ApiResult.Success(rejection) else result.map { ShareLinkIssue.Issued(it.toShareLink()) }
    }

    private companion object {
        const val SHARE_LINKS_PATH = "share-links"
        const val CONSENT_REQUIRED = "DOCTOR_VIEW_CONSENT_REQUIRED"
        const val NO_VISIBLE_ITEMS = "NO_VISIBLE_ITEMS"
    }
}
