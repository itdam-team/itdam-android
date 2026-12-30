package com.itdam.app.domain.repository

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.ShareLinkIssue

/** 03-06 QR 바로가기 시트와 05-01 건강 카드의 QR 열람 링크 */
public interface ShareLinkRepository {
    /** 열람 링크 새로 발급, 아직 열지 않은 이전 링크는 폐기하고 이미 연 웹 레포트는 열람 시간까지 유지 */
    public suspend fun issueShareLink(): ApiResult<ShareLinkIssue>
}
