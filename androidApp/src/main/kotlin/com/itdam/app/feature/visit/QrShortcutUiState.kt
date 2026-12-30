package com.itdam.app.feature.visit

import com.itdam.app.domain.model.ShareLinkIssue

/**
 * 03-06 QR 바로가기 시트 상태
 *
 * @param issue 마지막으로 받은 열람 링크 발급 결과, 다시 발급하는 동안에는 앞 QR을 그대로 보여 줌
 */
internal data class QrShortcutUiState(
    val isOpen: Boolean = false,
    val issue: ShareLinkIssue? = null,
    val isLoadFailed: Boolean = false,
) {
    val isLoading: Boolean get() = isOpen && issue == null && !isLoadFailed
}
