package com.itdam.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.today
import com.itdam.app.domain.model.NotificationKind
import com.itdam.app.domain.model.ReceivedNotification
import com.itdam.app.domain.repository.NotificationRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** 06-04 알림, 받은 알림을 종류별로 걸러 보여 줌 */
internal class NotificationsViewModel(
    private val notificationRepository: NotificationRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(NotificationsUiState(now = timeProvider.now()))
    val uiState: StateFlow<NotificationsUiState> = mutableUiState.asStateFlow()

    private var loadJob: Job? = null
    private var loadMoreJob: Job? = null

    /**
     * 고른 탭의 받은 알림 조회, 화면이 보일 때와 탭을 바꿀 때마다 부름
     * 앞서 불러온 알림이 있으면 조회하는 동안과 실패했을 때도 그대로 보여 줌
     */
    fun load() {
        // 앞의 조회를 멈춰 늦게 온 결과가 새로 불러온 목록을 덮지 않게 함
        loadJob?.cancel()
        mutableUiState.update { it.copy(isLoadFailed = false, now = timeProvider.now()) }
        val tab = mutableUiState.value.selectedTab
        loadJob =
            viewModelScope.launch {
                val page = notificationRepository.getReceivedNotifications(kind = tab.kind, cursor = null).getOrNull()
                if (page == null) {
                    mutableUiState.update { it.copy(isLoadFailed = true) }
                    return@launch
                }
                val before = mutableUiState.value.lists[tab]
                val list = before?.refreshedWith(page) ?: NotificationList(page.notifications, page.nextCursor)
                // 목록이 새로 바뀌었으면 앞 목록에 이어 붙이려던 조회는 쓸 수 없음
                if (list.nextCursor != before?.nextCursor) loadMoreJob?.cancel()
                mutableUiState.update { it.copy(lists = it.lists + (tab to list)) }
            }
    }

    /** 목록 끝에 가까워질 때 이어서 받은 알림 조회 */
    fun loadMore() {
        val tab = mutableUiState.value.selectedTab
        val cursor = mutableUiState.value.list?.nextCursor ?: return
        if (loadMoreJob?.isActive == true) return
        changeList(tab) { it.copy(isLoadMoreFailed = false) }
        loadMoreJob =
            viewModelScope.launch {
                val page = notificationRepository.getReceivedNotifications(kind = tab.kind, cursor = cursor).getOrNull()
                changeList(tab) { if (page == null) it.copy(isLoadMoreFailed = true) else it.plus(page) }
            }
    }

    /** 목록 끝의 [다시 시도], 불러오지 못한 묶음을 다시 조회 */
    fun retryEnd() {
        if (mutableUiState.value.list == null) load() else loadMore()
    }

    private fun changeList(
        tab: NotificationTab,
        change: (NotificationList) -> NotificationList,
    ) {
        mutableUiState.update { state ->
            val list = state.lists[tab] ?: return@update state
            state.copy(lists = state.lists + (tab to change(list)))
        }
    }

    /** 화면을 열어 둔 동안 지난 시간을 지금 기준으로 다시 맞춤 */
    fun updateNow() {
        mutableUiState.update { it.copy(now = timeProvider.now()) }
    }

    /** [전체] · [복약] · [진료] 탭 */
    fun selectTab(tab: NotificationTab) {
        if (tab == mutableUiState.value.selectedTab) return
        loadMoreJob?.cancel()
        mutableUiState.update { it.copy(selectedTab = tab) }
        load()
    }

    /** 알림을 눌렀을 때 홈에서 고를 날짜, 복약 알림은 그 알림의 날짜이고 진료 알림은 오늘 */
    fun homeDateOf(notification: ReceivedNotification): LocalDate =
        when (notification.kind) {
            NotificationKind.MEDICATION -> notification.targetDate ?: timeProvider.today()
            NotificationKind.VISIT -> timeProvider.today()
        }
}
