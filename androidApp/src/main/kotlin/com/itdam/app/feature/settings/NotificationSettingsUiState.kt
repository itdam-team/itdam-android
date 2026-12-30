package com.itdam.app.feature.settings

import com.itdam.app.domain.model.NotificationSettings
import com.itdam.app.feature.questionnaire.LoadState

/**
 * 06-03 알림 설정 화면 상태
 *
 * @param settings 토글은 저장을 기다리지 않고 바로 반영
 * @param isSaving 저장하는 중, 이때 누른 토글도 이어서 저장
 */
internal data class NotificationSettingsUiState(
    val loadState: LoadState = LoadState.Loading,
    val settings: NotificationSettings? = null,
    val isSaving: Boolean = false,
)

/** 06-03 알림 설정 화면에 한 번만 전하는 일 */
internal sealed interface NotificationSettingsEvent {
    /** 저장에 실패해 토글을 되돌리고 토스트 표시, 이어서 서버의 값으로 맞춤 */
    data object SaveFailed : NotificationSettingsEvent
}
