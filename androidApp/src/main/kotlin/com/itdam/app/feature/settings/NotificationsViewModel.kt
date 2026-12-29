package com.itdam.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.today
import com.itdam.app.domain.model.NotificationKind
import com.itdam.app.domain.model.ReceivedNotification
import com.itdam.app.domain.repository.NotificationRepository
import com.itdam.app.feature.questionnaire.LoadState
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

    /**
     * 받은 알림 조회, 화면이 보일 때마다 부름
     * 앞서 불러온 알림이 있으면 조회하는 동안과 실패했을 때도 그대로 보여 줌
     */
    fun load() {
        // 앞의 조회를 멈춰 늦게 온 결과가 새로 불러온 목록을 덮지 않게 함
        loadJob?.cancel()
        mutableUiState.update {
            it.copy(loadState = if (it.notifications == null) LoadState.Loading else LoadState.Loaded, now = timeProvider.now())
        }
        loadJob =
            viewModelScope.launch {
                val result = notificationRepository.getReceivedNotifications(kind = null, cursor = null)
                mutableUiState.update {
                    when {
                        result is ApiResult.Success -> it.copy(loadState = LoadState.Loaded, notifications = result.data.notifications)
                        it.notifications == null -> it.copy(loadState = LoadState.LoadFailed)
                        else -> it
                    }
                }
            }
    }

    /** 화면을 열어 둔 동안 지난 시간을 지금 기준으로 다시 맞춤 */
    fun updateNow() {
        mutableUiState.update { it.copy(now = timeProvider.now()) }
    }

    /** [전체] · [복약] · [진료] 탭 */
    fun selectTab(tab: NotificationTab) {
        mutableUiState.update { it.copy(selectedTab = tab) }
    }

    /** 알림을 눌렀을 때 홈에서 고를 날짜, 복약 알림은 그 알림의 날짜이고 진료 알림은 오늘 */
    fun homeDateOf(notification: ReceivedNotification): LocalDate =
        when (notification.kind) {
            NotificationKind.MEDICATION -> notification.targetDate ?: timeProvider.today()
            NotificationKind.VISIT -> timeProvider.today()
        }
}
