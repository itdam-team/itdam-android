package com.itdam.app.feature.healthcard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.domain.model.ConsentSaveResult
import com.itdam.app.domain.model.HealthCardSharingItem
import com.itdam.app.domain.repository.HealthCardSharingRepository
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

/** 05-03 건강 카드 공개 설정, 의료진 열람 동의와 철회, 항목 토글을 누를 때마다 저장 */
internal class HealthCardSharingViewModel(
    private val sharingRepository: HealthCardSharingRepository,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(HealthCardSharingUiState())
    val uiState: StateFlow<HealthCardSharingUiState> = mutableUiState.asStateFlow()

    private val eventChannel = Channel<HealthCardSharingEvent>(Channel.BUFFERED)
    val events: Flow<HealthCardSharingEvent> = eventChannel.receiveAsFlow()

    private var refreshJob: Job? = null

    // 화면에 들어올 때의 동의 문서 버전, 조회하지 못했으면 null이고 [동의하고 계속]을 누를 때 다시 조회
    private var documentVersion: String? = null

    init {
        load()
    }

    /** 열람 동의 상태와 공개 항목 조회, 불러오지 못하면 다시 시도 화면 */
    fun load() {
        mutableUiState.update { it.copy(loadState = LoadState.Loading) }
        viewModelScope.launch {
            // 버전 조회가 늦거나 실패해도 화면은 먼저 보여 줌
            launch { documentVersion = sharingRepository.getConsentDocumentVersion().getOrNull() }
            val result = sharingRepository.getSharingSettings()
            mutableUiState.update {
                if (result is ApiResult.Success) {
                    it.copy(loadState = LoadState.Loaded, settings = result.data)
                } else {
                    it.copy(loadState = LoadState.LoadFailed)
                }
            }
        }
    }

    /** 항목 토글, 누르는 대로 바로 바꿔 보여 주고 저장하지 못하면 되돌린 뒤 서버의 값으로 맞춤 */
    fun toggleItem(item: HealthCardSharingItem) {
        val state = mutableUiState.value
        val settings = state.settings
        if (!state.canToggle || settings == null) return
        val items = if (item in settings.visibleItems) settings.visibleItems - item else settings.visibleItems + item
        mutableUiState.update { it.copy(settings = settings.copy(visibleItems = items)) }
        save(onFailed = { it.copy(settings = settings) }) { sharingRepository.saveVisibleItems(items) }
    }

    /**
     * [동의하고 계속], 화면에 들어올 때의 문서 버전에 동의한 것으로 저장하고 들어온 화면으로 돌아감
     * 그사이 문서가 바뀌었으면 새 버전에 저절로 동의하지 않도록 새 버전을 조회해 두고 다시 누르게 함
     * 화면이 넘어가는 동안 또 누르면 앞 화면까지 닫히므로, 저장한 뒤에도 이 화면을 떠날 때까지 저장 중으로 둠
     */
    fun agree() {
        if (mutableUiState.value.isSaving) return
        refreshJob?.cancel()
        mutableUiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val event =
                when (saveConsent()) {
                    ConsentSaveResult.SAVED -> {
                        HealthCardSharingEvent.Agreed
                    }

                    ConsentSaveResult.DOCUMENTS_CHANGED -> {
                        documentVersion = sharingRepository.getConsentDocumentVersion().getOrNull()
                        HealthCardSharingEvent.DocumentsChanged
                    }

                    null -> {
                        HealthCardSharingEvent.SaveFailed
                    }
                }
            if (event != HealthCardSharingEvent.Agreed) mutableUiState.update { it.copy(isSaving = false) }
            eventChannel.send(event)
            if (event == HealthCardSharingEvent.SaveFailed) refreshSettings()
        }
    }

    /** 열람 동의 저장, 문서 버전을 조회하지 못했거나 저장하지 못했으면 null */
    private suspend fun saveConsent(): ConsentSaveResult? {
        val version = documentVersion ?: sharingRepository.getConsentDocumentVersion().getOrNull() ?: return null
        documentVersion = version
        return sharingRepository.agreeToDoctorView(version).getOrNull()
    }

    /** [동의 철회], 확인 팝업을 띄움 */
    fun requestWithdraw() {
        if (mutableUiState.value.isSaving) return
        mutableUiState.update { it.copy(isWithdrawDialogOpen = true) }
    }

    /** 철회 확인 팝업의 [취소]나 바깥, 동의 유지 */
    fun dismissWithdrawDialog() {
        mutableUiState.update { it.copy(isWithdrawDialogOpen = false) }
    }

    /** 철회 확인 팝업의 [철회], 이 화면에 머물며 동의 전 모습으로 바뀜 */
    fun withdraw() {
        if (mutableUiState.value.isSaving) return
        mutableUiState.update { it.copy(isWithdrawDialogOpen = false) }
        save(
            onSaved = { mutableUiState.update { it.copy(settings = it.settings?.copy(consentedOn = null)) } },
        ) { sharingRepository.withdrawDoctorViewConsent() }
    }

    /** [뒤로], 저장 중에 나가면 저장이 취소되어 끈 항목이 계속 공개될 수 있어 참을 돌려주고 화면에 머묾 */
    fun requestLeave(): Boolean = mutableUiState.value.isSaving

    private fun save(
        onSaved: suspend () -> Unit = {},
        onFailed: (HealthCardSharingUiState) -> HealthCardSharingUiState = { it },
        request: suspend () -> ApiResult<Unit>,
    ) {
        refreshJob?.cancel()
        mutableUiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val isSaved = request() is ApiResult.Success
            if (isSaved) {
                onSaved()
            } else {
                mutableUiState.update(onFailed)
                eventChannel.send(HealthCardSharingEvent.SaveFailed)
            }
            mutableUiState.update { it.copy(isSaving = false) }
            if (!isSaved) refreshSettings()
        }
    }

    /**
     * 저장에 실패한 뒤 서버의 공개 설정을 다시 조회, 조회하지 못하면 그대로 둠
     * 응답만 받지 못하고 저장됐으면 꺼진 것으로 보이는 항목이 공개될 수 있고, 다른 기기에서 동의를 철회했으면 계속 실패함
     */
    private fun refreshSettings() {
        refreshJob =
            viewModelScope.launch {
                val settings = sharingRepository.getSharingSettings().getOrNull() ?: return@launch
                mutableUiState.update { it.copy(settings = settings) }
            }
    }
}
