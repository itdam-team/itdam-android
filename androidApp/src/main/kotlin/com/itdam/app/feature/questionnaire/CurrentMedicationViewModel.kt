package com.itdam.app.feature.questionnaire

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.repository.MedicationBundleRepository
import com.itdam.app.domain.repository.QuestionnaireRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 01-12 지금 먹는 약, 있나요 답과 등록한 약 묶음 보기 · 삭제, [다음으로] · [건너뛰기] 저장 처리 */
internal class CurrentMedicationViewModel(
    private val questionnaireRepository: QuestionnaireRepository,
    private val medicationBundleRepository: MedicationBundleRepository,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(CurrentMedicationUiState())
    val uiState: StateFlow<CurrentMedicationUiState> = mutableUiState.asStateFlow()

    private val eventChannel = Channel<CurrentMedicationEvent>(Channel.BUFFERED)
    val events: Flow<CurrentMedicationEvent> = eventChannel.receiveAsFlow()

    // 묶음이 없을 때 [있어요]를 눌러 약 등록으로 갔는지, 돌아와서 묶음이 생겼으면 [있어요]를 고름
    private var isWaitingForRegister = false

    init {
        load()
    }

    /** 이 항목의 답과 등록한 묶음 조회, 불러오지 못하면 다시 시도 화면 */
    fun load() {
        mutableUiState.update { it.copy(loadState = LoadState.Loading) }
        viewModelScope.launch {
            val answer = questionnaireRepository.getCurrentMedicationAnswer()
            val bundles = medicationBundleRepository.getBundles()
            if (answer !is ApiResult.Success || bundles !is ApiResult.Success) {
                mutableUiState.update { it.copy(loadState = LoadState.LoadFailed) }
                return@launch
            }
            // 묶음을 모두 지우고 [다음으로] 없이 나갔으면 저장된 답은 [있어요]로 남으므로, 묶음이 없으면 [있어요]를 풀어 보여 줌
            val presence =
                answer.data
                    .takeIf { it in CurrentMedicationOptions }
                    ?.takeUnless { it == PresenceAnswer.YES && bundles.data.isEmpty() }
            mutableUiState.update {
                it.copy(loadState = LoadState.Loaded, presence = presence, savedPresence = presence, bundles = bundles.data)
            }
        }
    }

    /** 약 등록 · 수정 화면에서 돌아올 때 묶음만 다시 조회, 고른 답은 유지 */
    fun refreshBundles() {
        if (mutableUiState.value.loadState != LoadState.Loaded) return
        viewModelScope.launch {
            val result = medicationBundleRepository.getBundles()
            if (result is ApiResult.Success) applyBundles(result.data)
        }
    }

    /**
     * [있어요]는 묶음이 있을 때만 고르고, 없으면 고르지 않고 04-04로 이동 (2026-12-14 사용자 결정)
     * [없어요] · [잘 몰라요]는 묶음이 있으면 등록한 약을 지울지 묻는 팝업을 띄움
     */
    fun selectPresence(presence: PresenceAnswer) {
        val state = mutableUiState.value
        when {
            presence == PresenceAnswer.YES && state.bundles.isEmpty() -> {
                isWaitingForRegister = true
                viewModelScope.launch { eventChannel.send(CurrentMedicationEvent.GoToRegister) }
            }

            presence != PresenceAnswer.YES && state.bundles.isNotEmpty() -> {
                mutableUiState.update { it.copy(clearingPresence = presence) }
            }

            else -> {
                mutableUiState.update { it.copy(presence = presence) }
            }
        }
    }

    /** 등록한 약을 지울지 묻는 팝업의 [삭제], 묶음을 모두 지우고 답을 바꿈 */
    fun confirmClearBundles() {
        val state = mutableUiState.value
        val nextPresence = state.clearingPresence ?: return
        mutableUiState.update { it.copy(clearingPresence = null, isSaving = true) }
        viewModelScope.launch {
            val failed = state.bundles.any { medicationBundleRepository.deleteBundle(it.id) !is ApiResult.Success }
            if (failed) {
                reloadBundlesAfterFailure()
            } else {
                mutableUiState.update { it.copy(presence = nextPresence) }
                applyBundles(emptyList())
            }
            mutableUiState.update { it.copy(isSaving = false) }
        }
    }

    /** 등록한 약을 지울지 묻는 팝업의 [취소]나 바깥, [있어요]를 유지 */
    fun dismissClearBundles() {
        mutableUiState.update { it.copy(clearingPresence = null) }
    }

    /** 묶음 카드의 [수정하기] · [접기], 여러 묶음을 함께 펼칠 수 있음 (2026-12-14 사용자 결정) */
    fun toggleExpanded(bundleId: String) {
        mutableUiState.update { state ->
            val expanded = state.expandedBundleIds
            state.copy(expandedBundleIds = if (bundleId in expanded) expanded - bundleId else expanded + bundleId)
        }
    }

    /** 펼친 카드의 [삭제하기], 삭제 확인 팝업을 띄움 */
    fun requestDeleteBundle(bundleId: String) {
        mutableUiState.update { it.copy(deletingBundleId = bundleId) }
    }

    /** 삭제 확인 팝업의 [삭제], 묶음과 그 안의 약을 바로 삭제 */
    fun confirmDeleteBundle() {
        val bundleId = mutableUiState.value.deletingBundleId ?: return
        mutableUiState.update { it.copy(deletingBundleId = null, isSaving = true) }
        viewModelScope.launch {
            if (medicationBundleRepository.deleteBundle(bundleId) is ApiResult.Success) {
                applyBundles(mutableUiState.value.bundles.filterNot { it.id == bundleId })
            } else {
                reloadBundlesAfterFailure()
            }
            mutableUiState.update { it.copy(isSaving = false) }
        }
    }

    /** 삭제 확인 팝업의 [취소]나 바깥, 팝업만 닫음 */
    fun dismissDeleteBundle() {
        mutableUiState.update { it.copy(deletingBundleId = null) }
    }

    /** 펼친 카드의 [약 내용 수정], 04-05로 이동 */
    fun editBundle() {
        viewModelScope.launch { eventChannel.send(CurrentMedicationEvent.GoToConfirm) }
    }

    /** [약 추가하기], 묶음을 하나 더 등록하러 04-04로 이동 */
    fun addBundle() {
        viewModelScope.launch { eventChannel.send(CurrentMedicationEvent.GoToRegister) }
    }

    /** [다음으로], 고른 답 저장 */
    fun goNext() {
        val state = mutableUiState.value
        if (!state.canGoNext) return
        val presence = state.presence ?: return
        mutableUiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val event =
                when (questionnaireRepository.saveCurrentMedicationAnswer(presence)) {
                    is ApiResult.Success -> {
                        mutableUiState.update { it.copy(savedPresence = presence) }
                        CurrentMedicationEvent.Saved
                    }

                    else -> {
                        CurrentMedicationEvent.SaveFailed
                    }
                }
            mutableUiState.update { it.copy(isSaving = false) }
            eventChannel.send(event)
        }
    }

    /** [건너뛰기], 건너뜀으로 저장 */
    fun skip() {
        if (mutableUiState.value.isSaving) return
        mutableUiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val event =
                when (questionnaireRepository.skipItem(QuestionnaireItem.CURRENT_MEDICATION)) {
                    is ApiResult.Success -> CurrentMedicationEvent.Skipped
                    else -> CurrentMedicationEvent.SaveFailed
                }
            mutableUiState.update { it.copy(isSaving = false) }
            eventChannel.send(event)
        }
    }

    /** [뒤로], 바뀐 답이 있으면 나가기 확인 팝업을 띄우고 참을 돌려주며 없으면 거짓 */
    fun requestLeave(): Boolean {
        if (!mutableUiState.value.hasChanges) return false
        mutableUiState.update { it.copy(isLeaveDialogOpen = true) }
        return true
    }

    /** 나가기 확인 팝업의 [취소]나 바깥, 팝업만 닫고 답 유지 */
    fun dismissLeaveDialog() {
        mutableUiState.update { it.copy(isLeaveDialogOpen = false) }
    }

    /**
     * 새 묶음 목록 반영, 약 등록에서 돌아와 묶음이 생겼으면 [있어요]를 고름
     * 묶음이 모두 없어지면 [있어요]를 풀어 다시 고르게 함
     */
    private fun applyBundles(bundles: List<MedicationBundle>) {
        val shouldSelectYes = isWaitingForRegister && bundles.isNotEmpty()
        if (bundles.isNotEmpty()) isWaitingForRegister = false
        mutableUiState.update { state ->
            val presence =
                when {
                    shouldSelectYes -> PresenceAnswer.YES
                    bundles.isEmpty() && state.presence == PresenceAnswer.YES -> null
                    else -> state.presence
                }
            state.copy(
                bundles = bundles,
                presence = presence,
                expandedBundleIds = state.expandedBundleIds.filter { id -> bundles.any { it.id == id } }.toSet(),
            )
        }
    }

    /** 삭제가 실패하면 서버의 묶음 목록으로 맞추고 저장 실패 토스트 (2026-12-14 사용자 결정) */
    private suspend fun reloadBundlesAfterFailure() {
        val result = medicationBundleRepository.getBundles()
        if (result is ApiResult.Success) applyBundles(result.data)
        eventChannel.send(CurrentMedicationEvent.SaveFailed)
    }
}

/** 01-12에서 고를 수 있는 답 세 개 */
internal val CurrentMedicationOptions = listOf(PresenceAnswer.YES, PresenceAnswer.NO, PresenceAnswer.NOT_SURE)
