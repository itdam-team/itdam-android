package com.itdam.app.feature.settings

import com.itdam.app.domain.model.NotificationKind
import com.itdam.app.domain.model.ReceivedNotification
import com.itdam.app.domain.model.ReceivedNotificationPage
import com.itdam.app.feature.questionnaire.LoadState
import kotlin.time.Instant

/**
 * 06-04 알림 화면 상태
 *
 * @param lists 탭마다 불러온 알림, 아직 불러오지 않은 탭은 없음
 * @param isLoadFailed 고른 탭의 첫 묶음을 불러오지 못했는지
 * @param now 지난 시간을 세는 기준
 */
internal data class NotificationsUiState(
    val now: Instant,
    val lists: Map<NotificationTab, NotificationList> = emptyMap(),
    val selectedTab: NotificationTab = NotificationTab.ALL,
    val isLoadFailed: Boolean = false,
) {
    /** 고른 탭의 알림, 불러오기 전이면 null */
    val list: NotificationList?
        get() = lists[selectedTab]

    /** 화면에 보일 알림, 고른 탭을 불러오기 전에는 전체 탭에서 이미 받은 것을 걸러 먼저 보여 줌 */
    val visibleNotifications: List<ReceivedNotification>
        get() =
            list?.notifications
                ?: lists[NotificationTab.ALL]?.notifications.orEmpty().filter { it.kind == selectedTab.kind }

    /** 목록 끝에 보일 것 */
    val listEnd: NotificationListEnd
        get() {
            val list = list
            return when {
                list == null -> if (isLoadFailed) NotificationListEnd.FAILED else NotificationListEnd.LOADING
                list.isLoadMoreFailed -> NotificationListEnd.FAILED
                list.nextCursor != null -> NotificationListEnd.LOADING
                list.notifications.isEmpty() -> NotificationListEnd.EMPTY
                else -> NotificationListEnd.NONE
            }
        }

    val loadState: LoadState
        get() =
            when {
                lists.isNotEmpty() -> LoadState.Loaded
                isLoadFailed -> LoadState.LoadFailed
                else -> LoadState.Loading
            }
}

/**
 * 탭 하나에 불러온 알림, 최근 순
 *
 * @param nextCursor 이어서 조회할 때 넘기는 값, 더 없으면 null
 * @param isLoadMoreFailed 이어서 불러오지 못했는지, 다시 시도를 누를 때까지 스스로 다시 조회하지 않음
 */
internal data class NotificationList(
    val notifications: List<ReceivedNotification>,
    val nextCursor: String?,
    val isLoadMoreFailed: Boolean = false,
) {
    /** 이어서 불러온 묶음을 뒤에 붙임, 그사이 온 알림 때문에 겹친 것은 한 번만 */
    fun plus(page: ReceivedNotificationPage): NotificationList =
        NotificationList((notifications + page.notifications).distinctBy { it.id }, page.nextCursor)

    /** 새로 조회한 첫 묶음 [page]를 앞에 붙임, 보던 알림과 이어지지 않으면 보던 것을 버림 */
    fun refreshedWith(page: ReceivedNotificationPage): NotificationList {
        val ids = page.notifications.map { it.id }.toSet()
        val isConnected = page.nextCursor != null && notifications.any { it.id in ids }
        return if (isConnected) {
            NotificationList(page.notifications + notifications.filterNot { it.id in ids }, nextCursor)
        } else {
            NotificationList(page.notifications, page.nextCursor)
        }
    }
}

/** 06-04 목록 끝에 보일 것 */
internal enum class NotificationListEnd {
    /** 모두 불러옴 */
    NONE,

    /** 받은 알림이 하나도 없음 */
    EMPTY,

    /** 더 불러오는 중이거나 불러올 것이 남음 */
    LOADING,

    /** 불러오지 못해 다시 시도를 기다림 */
    FAILED,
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
