package com.itdam.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.domain.model.NotificationSettings
import com.itdam.app.domain.repository.NotificationRepository
import com.itdam.app.feature.questionnaire.LoadState
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 06-03 알림 설정, 복약 · 진료 알림을 켜고 끄는 대로 저장 */
internal class NotificationSettingsViewModel(
    private val notificationRepository: NotificationRepository,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(NotificationSettingsUiState())
    val uiState: StateFlow<NotificationSettingsUiState> = mutableUiState.asStateFlow()

    private val eventChannel = Channel<NotificationSettingsEvent>(Channel.BUFFERED)
    val events: Flow<NotificationSettingsEvent> = eventChannel.receiveAsFlow()

    private var refreshJob: Job? = null

    init {
        load()
    }

    /** 알림 설정 조회, 불러오지 못하면 다시 시도 화면 */
    fun load() {
        mutableUiState.update { it.copy(loadState = LoadState.Loading) }
        viewModelScope.launch {
            val result = notificationRepository.getNotificationSettings()
            mutableUiState.update {
                if (result is ApiResult.Success) {
                    it.copy(loadState = LoadState.Loaded, settings = result.data)
                } else {
                    it.copy(loadState = LoadState.LoadFailed)
                }
            }
        }
    }

    /** 복약 알림 토글 */
    fun toggleMedication() = save { it.copy(isMedicationEnabled = !it.isMedicationEnabled) }

    /** 진료 관련 알림 토글 */
    fun toggleVisit() = save { it.copy(isVisitEnabled = !it.isVisitEnabled) }

    /** [뒤로], 저장 중에 나가면 저장이 취소될 수 있어 참을 돌려주고 화면에 머묾 */
    fun requestLeave(): Boolean = mutableUiState.value.isSaving

    // 누르는 대로 바로 바꿔 보여 주고, 저장하는 동안 누른 것은 앞의 저장이 끝나면 마지막 상태를 이어서 저장
    private fun save(change: (NotificationSettings) -> NotificationSettings) {
        val state = mutableUiState.value
        val before = state.settings ?: return
        mutableUiState.update { it.copy(settings = change(before)) }
        if (state.isSaving) return
        refreshJob?.cancel()
        mutableUiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            var saved = before
            var isFailed = false
            while (!isFailed) {
                val settings = mutableUiState.value.settings ?: break
                if (settings == saved) break
                val result = notificationRepository.saveNotificationSettings(settings.isMedicationEnabled, settings.isVisitEnabled)
                if (result is ApiResult.Success) saved = settings else isFailed = true
            }
            mutableUiState.update { it.copy(settings = saved, isSaving = false) }
            if (isFailed) {
                eventChannel.send(NotificationSettingsEvent.SaveFailed)
                refresh()
            }
        }
    }

    /** 저장에 실패해도 응답만 받지 못하고 저장됐을 수 있어 서버의 값을 다시 조회, 조회하지 못하면 그대로 둠 */
    private fun refresh() {
        refreshJob =
            viewModelScope.launch {
                val settings = notificationRepository.getNotificationSettings().getOrNull() ?: return@launch
                mutableUiState.update { it.copy(settings = settings) }
            }
    }
}
