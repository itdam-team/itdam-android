package com.itdam.app.feature.settings

import com.itdam.app.domain.model.NotificationKind
import com.itdam.app.domain.model.ReceivedNotification
import com.itdam.app.feature.questionnaire.LoadState
import kotlin.time.Instant

/**
 * 06-04 알림 화면 상태
 *
 * @param notifications 받은 알림 전체, 불러오기 전이면 null
 * @param now 지난 시간을 세는 기준
 */
internal data class NotificationsUiState(
    val now: Instant,
    val loadState: LoadState = LoadState.Loading,
    val notifications: List<ReceivedNotification>? = null,
    val selectedTab: NotificationTab = NotificationTab.ALL,
) {
    /** 고른 탭에 보일 알림 */
    val visibleNotifications: List<ReceivedNotification>
        get() = notifications.orEmpty().filter { selectedTab.kind == null || it.kind == selectedTab.kind }
}

/** 06-04 탭, High fi 순서, [kind]가 null이면 모든 알림 */
internal enum class NotificationTab(
    val label: String,
    val kind: NotificationKind?,
) {
    ALL("전체", null),
    MEDICATION("복약", NotificationKind.MEDICATION),
    VISIT("진료", NotificationKind.VISIT),
}
