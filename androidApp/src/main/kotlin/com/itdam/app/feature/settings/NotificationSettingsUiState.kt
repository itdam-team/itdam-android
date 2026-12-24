package com.itdam.app.feature.settings

import com.itdam.app.domain.model.NotificationSettings
import com.itdam.app.feature.questionnaire.LoadState

/** 06-03 알림 설정 화면 상태 */
internal data class NotificationSettingsUiState(
    val loadState: LoadState = LoadState.Loading,
    val settings: NotificationSettings? = null,
    val isSaving: Boolean = false,
)

/** 06-03 알림 설정 화면에 한 번만 전하는 일 */
internal sealed interface NotificationSettingsEvent {
    /** 저장에 실패해 토글을 되돌리고 토스트 표시 */
    data object SaveFailed : NotificationSettingsEvent
}
