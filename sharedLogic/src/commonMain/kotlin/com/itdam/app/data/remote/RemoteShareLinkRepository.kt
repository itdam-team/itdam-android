package com.itdam.app.data.remote

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.map
import com.itdam.app.core.result.safeApiCall
import com.itdam.app.domain.model.ShareLinkIssue
import com.itdam.app.domain.repository.ShareLinkRepository
import io.ktor.client.HttpClient
import io.ktor.client.request.post
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** 서버에서 QR 열람 링크 발급 */
internal class RemoteShareLinkRepository(
    private val client: HttpClient,
) : ShareLinkRepository {
    private val issueMutex = Mutex()

    /**
     * 열람 링크 발급, 앞 발급 요청이 끝난 뒤에 다음 요청을 보냄
     * 요청 도중 취소하면 서버가 앞 요청을 나중에 처리해 새 링크를 폐기할 수 있어, 보낸 요청은 취소돼도 끝까지 기다림
     */
    override suspend fun issueShareLink(): ApiResult<ShareLinkIssue> =
        issueMutex.withLock {
            val result = withContext(NonCancellable) { requestShareLink() }
            // 기다리는 동안 취소됐으면 닫힌 화면에 결과를 돌려주지 않음
            currentCoroutineContext().ensureActive()
            result
        }

    /** 발급 요청, 동의가 없거나 보여 줄 항목이 없어 거절되면 실패가 아니라 그 안내로 돌려줌 */
    private suspend fun requestShareLink(): ApiResult<ShareLinkIssue> {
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
