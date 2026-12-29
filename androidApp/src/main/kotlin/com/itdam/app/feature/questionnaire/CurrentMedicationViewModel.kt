package com.itdam.app.feature.questionnaire

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.result.isBundlesExist
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.today
import com.itdam.app.domain.model.InputDraftKey
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.repository.MedicationBundleRepository
import com.itdam.app.domain.repository.QuestionnaireRepository
import com.itdam.app.domain.rule.MedicationLimits
import com.itdam.app.domain.rule.limitedInput
import com.itdam.app.feature.draft.InputDraftSaver
import com.itdam.app.feature.medication.CapturedEnvelope
import com.itdam.app.feature.medication.MedicationRegisterHost
import com.itdam.app.feature.medication.withSaved
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 01-12 지금 먹는 약, 있나요 답과 묶음 이름 입력, 04-05에서 저장 · 수정 · 삭제한 약봉투 반영, [다음으로] · [건너뛰기] 저장 처리 */
internal class CurrentMedicationViewModel(
    private val questionnaireRepository: QuestionnaireRepository,
    private val medicationBundleRepository: MedicationBundleRepository,
    private val timeProvider: TimeProvider,
    private val inputDraftSaver: InputDraftSaver,
) : ViewModel(),
    MedicationRegisterHost {
    private val mutableUiState = MutableStateFlow(CurrentMedicationUiState())
    val uiState: StateFlow<CurrentMedicationUiState> = mutableUiState.asStateFlow()

    private val eventChannel = Channel<CurrentMedicationEvent>(Channel.BUFFERED)
    val events: Flow<CurrentMedicationEvent> = eventChannel.receiveAsFlow()

    override var capturedEnvelope: CapturedEnvelope? = null
        private set

    private var loadJob: Job? = null
    private var isDraftChecked = false

    init {
        load()
    }

    /** 이 항목의 답과 등록한 묶음 조회, 등록한 묶음이 있으면 저장된 답과 관계없이 [있어요], 불러오지 못하면 다시 시도 화면 */
    fun load() {
        mutableUiState.update { it.copy(loadState = LoadState.Loading) }
        loadJob?.cancel()
        loadJob =
            viewModelScope.launch {
                val answer = questionnaireRepository.getCurrentMedicationAnswer()
                val bundles = medicationBundleRepository.getBundles()
                if (answer !is ApiResult.Success || bundles !is ApiResult.Success) {
                    mutableUiState.update { it.copy(loadState = LoadState.LoadFailed) }
                    return@launch
                }
                val presence = if (bundles.data.isNotEmpty()) PresenceAnswer.YES else answer.data.toInitialPresence()
                mutableUiState.update {
                    it.copy(
                        loadState = LoadState.Loaded,
                        presence = presence,
                        savedPresence = presence,
                        bundles = bundles.data,
                        hadBundles = bundles.data.isNotEmpty(),
                        today = timeProvider.today(),
                    )
                }
            }
    }

    /**
     * [있어요]를 고르면 묶음 이름 칸과 등록 버튼이 나타남
     * [없어요]는 묶음이 있으면 등록한 약을 지울지 묻는 팝업을 띄움, 저장 중에는 바꾸지 않음
     */
    fun selectPresence(presence: PresenceAnswer) {
        if (mutableUiState.value.isSaving) return
        if (presence == PresenceAnswer.NO && mutableUiState.value.bundles.isNotEmpty()) {
            mutableUiState.update { it.copy(isClearDialogOpen = true) }
        } else {
            mutableUiState.update { it.copy(presence = presence) }
        }
    }

    /**
     * 등록한 약을 지울지 묻는 팝업의 [삭제], 묶음 삭제와 [없어요] 저장을 한 번에 처리
     * 답을 [다음으로]까지 미루면 그 전에 나갔을 때 약 없이 [있어요]만 남음
     */
    fun confirmClearBundles() {
        if (mutableUiState.value.isSaving) return
        mutableUiState.update { it.copy(isClearDialogOpen = false, isSaving = true) }
        viewModelScope.launch {
            if (questionnaireRepository.clearCurrentMedications() is ApiResult.Success) {
                mutableUiState.update {
                    it.copy(bundles = emptyList(), presence = PresenceAnswer.NO, savedPresence = PresenceAnswer.NO)
                }
            } else {
                reloadBundlesAfterFailure()
            }
            mutableUiState.update { it.copy(isSaving = false) }
        }
    }

    /** 등록한 약을 지울지 묻는 팝업의 [취소]나 바깥, [있어요]를 유지 */
    fun dismissClearBundles() {
        mutableUiState.update { it.copy(isClearDialogOpen = false) }
    }

    /** 묶음 이름 칸 입력, 최대 글자 수를 넘는 글자는 받지 않고 저장 중에는 바꾸지 않음 */
    fun changeBundleName(name: String) {
        if (mutableUiState.value.isSaving) return
        mutableUiState.update { it.copy(bundleName = limitedInput(it.bundleName, name, MedicationLimits.BUNDLE_NAME_MAX_LENGTH)) }
    }

    /** 화면이 처음 보일 때 한 번, 저장하지 않고 남은 새 약 등록이 있으면 이어서 할지 물음 */
    fun checkDraft() {
        if (isDraftChecked) return
        isDraftChecked = true
        viewModelScope.launch {
            if (inputDraftSaver.getDraft(InputDraftKey.Medication) != null) mutableUiState.update { it.copy(isResumeDialogOpen = true) }
        }
    }

    /** "등록하던 약이 있어요"의 [새로 등록], 적던 내용을 지움 */
    fun startNew() {
        dismissResumeDialog()
        inputDraftSaver.delete(InputDraftKey.Medication)
    }

    /** "등록하던 약이 있어요"의 바깥이나 [이어서 등록], 적던 내용은 그대로 */
    fun dismissResumeDialog() {
        mutableUiState.update { it.copy(isResumeDialogOpen = false) }
    }

    override fun holdEnvelope(envelope: CapturedEnvelope) {
        capturedEnvelope = envelope
    }

    override fun releaseEnvelope() {
        capturedEnvelope = null
    }

    /** 저장된 묶음을 카드로 쌓고(이미 있는 묶음이면 그 카드를 바꿈) 이름 칸을 비움, 약을 등록하면 [있어요] 답도 함께 저장되어 저장된 답으로 봄 */
    override fun onBundleSaved(bundle: MedicationBundle) {
        updateLoaded {
            it.copy(
                bundleName = "",
                bundles = it.bundles.withSaved(bundle),
                hadBundles = true,
                presence = PresenceAnswer.YES,
                savedPresence = PresenceAnswer.YES,
            )
        }
    }

    /** 그 카드만 바꾸고 적던 이름은 그대로 */
    override fun onBundleUpdated(bundle: MedicationBundle) {
        updateLoaded { state -> state.copy(bundles = state.bundles.map { if (it.id == bundle.id) bundle else it }) }
    }

    /** 그 카드를 없앰, 묶음이 모두 없어져도 [있어요]는 그대로 두고 [다음으로]만 끔 */
    override fun onBundleDeleted(bundleId: String) {
        updateLoaded { state -> state.copy(bundles = state.bundles.filterNot { it.id == bundleId }) }
    }

    /**
     * [다음으로], 고른 답 저장, 확인 팝업이 열려 있으면 저장하지 않음
     * 화면에 없던 약봉투가 서버에 있어 [없어요]가 거절되면 카드를 다시 불러와 지울지 물음
     */
    fun goNext() {
        val state = mutableUiState.value
        if (!state.canGoNext || state.isAnyDialogOpen) return
        val presence = state.presence ?: return
        mutableUiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = questionnaireRepository.saveCurrentMedicationAnswer(presence)
            val event =
                when {
                    result is ApiResult.Success -> {
                        mutableUiState.update { it.copy(savedPresence = presence) }
                        CurrentMedicationEvent.Saved
                    }

                    result.isBundlesExist && askToClearSavedBundles() -> {
                        null
                    }

                    else -> {
                        CurrentMedicationEvent.SaveFailed
                    }
                }
            mutableUiState.update { it.copy(isSaving = false) }
            event?.let { eventChannel.send(it) }
        }
    }

    /** [건너뛰기], 건너뜀으로 저장, 확인 팝업이 열려 있으면 저장하지 않음 */
    fun skip() {
        val state = mutableUiState.value
        if (state.isSaving || state.isAnyDialogOpen) return
        mutableUiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val event =
                when (questionnaireRepository.saveCurrentMedicationAnswer(PresenceAnswer.SKIPPED)) {
                    is ApiResult.Success -> CurrentMedicationEvent.Skipped
                    else -> CurrentMedicationEvent.SaveFailed
                }
            mutableUiState.update { it.copy(isSaving = false) }
            eventChannel.send(event)
        }
    }

    /**
     * [뒤로], 바뀐 답이 있으면 나가기 확인 팝업을 띄우고 참을 돌려주며 없으면 거짓
     * 저장 중에 나가면 저장이 취소될 수 있어, 팝업 없이 참을 돌려주고 화면에 머묾
     */
    fun requestLeave(): Boolean {
        val state = mutableUiState.value
        if (state.isSaving) return true
        if (!state.hasChanges) return false
        mutableUiState.update { it.copy(isLeaveDialogOpen = true) }
        return true
    }

    /** 나가기 확인 팝업의 [취소]나 바깥, 팝업만 닫고 답 유지 */
    fun dismissLeaveDialog() {
        mutableUiState.update { it.copy(isLeaveDialogOpen = false) }
    }

    /** 04-05의 결과 반영, 앱이 종료됐다 다시 열려 아직 불러오는 중이면 바뀐 묶음이 빠지지 않도록 다시 조회 */
    private fun updateLoaded(change: (CurrentMedicationUiState) -> CurrentMedicationUiState) {
        if (mutableUiState.value.loadState == LoadState.Loaded) mutableUiState.update(change) else load()
    }

    /** 서버에 있는 약봉투로 카드를 채우고 지울지 묻는 팝업을 띄움, [취소]하면 카드가 보이도록 답은 [있어요]로 되돌림, 불러오지 못하면 거짓 */
    private suspend fun askToClearSavedBundles(): Boolean {
        val bundles = medicationBundleRepository.getBundles().getOrNull().orEmpty()
        if (bundles.isEmpty()) return false
        mutableUiState.update {
            it.copy(
                bundles = bundles,
                hadBundles = true,
                presence = PresenceAnswer.YES,
                savedPresence = PresenceAnswer.YES,
                isClearDialogOpen = true,
            )
        }
        return true
    }

    /** 응답만 받지 못하고 삭제는 됐을 수 있어 묶음 목록을 다시 맞추고 저장 실패 토스트 */
    private suspend fun reloadBundlesAfterFailure() {
        val result = medicationBundleRepository.getBundles()
        if (result is ApiResult.Success) mutableUiState.update { it.copy(bundles = result.data) }
        eventChannel.send(CurrentMedicationEvent.SaveFailed)
    }
}
