package com.itdam.app.feature.medication

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.isNotFound
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.today
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationBundleInput
import com.itdam.app.domain.repository.MedicationBundleRepository
import com.itdam.app.domain.rule.MedicationDraft
import com.itdam.app.domain.rule.asksMedicationNotification
import com.itdam.app.domain.rule.toDraft
import com.itdam.app.domain.rule.toInput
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

/**
 * 04-02 먹는 약, 등록한 약봉투 조회와 펼치기, 약 하나를 04-06 시트에서 고쳐 바로 저장
 * 저장한 뒤 매일 먹는 약이 처음 생긴 약봉투는 복약 알림을 받을지 물음
 */
internal class MedicationListViewModel(
    private val medicationBundleRepository: MedicationBundleRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(MedicationListUiState(today = timeProvider.today()))
    val uiState: StateFlow<MedicationListUiState> = mutableUiState.asStateFlow()

    private val eventChannel = Channel<MedicationListEvent>(Channel.BUFFERED)
    val events: Flow<MedicationListEvent> = eventChannel.receiveAsFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    /** 등록한 약봉투 조회, 불러오지 못하면 다시 시도 화면 */
    fun load() {
        mutableUiState.update { it.copy(today = timeProvider.today(), loadState = LoadState.Loading) }
        // 앞의 조회를 멈춰 늦게 온 결과가 새로 불러온 목록을 덮지 않게 함
        loadJob?.cancel()
        loadJob =
            viewModelScope.launch {
                if (!fetchBundles()) mutableUiState.update { it.copy(loadState = LoadState.LoadFailed) }
            }
    }

    /** 약봉투를 등록하거나 고치고 돌아올 때 불러오는 표시 없이 다시 조회, 실패하면 보이던 목록 유지 */
    fun refresh() {
        if (mutableUiState.value.loadState != LoadState.Loaded) return
        mutableUiState.update { it.copy(today = timeProvider.today()) }
        loadJob?.cancel()
        loadJob = viewModelScope.launch { fetchBundles() }
    }

    /** 묶음 줄을 눌러 펼치거나 접음, 여러 약봉투를 함께 펼칠 수 있음 */
    fun toggleExpanded(bundleId: String) {
        mutableUiState.update { state ->
            val expanded = state.expandedBundleIds
            state.copy(expandedBundleIds = if (bundleId in expanded) expanded - bundleId else expanded + bundleId)
        }
    }

    /** 약 줄의 연필, 그 약이 채워진 04-06 시트를 엶 */
    fun editMedication(
        bundle: MedicationBundle,
        medicationId: String,
    ) {
        val medication = bundle.medications.find { it.id == medicationId } ?: return
        mutableUiState.update {
            it.copy(
                editing =
                    EditingListMedication(
                        medicationId = medicationId,
                        startDate = bundle.startDate,
                        sheet = EditingMedication(initial = medication.toInput().toDraft(), index = bundle.medications.indexOf(medication)),
                    ),
            )
        }
    }

    /** 04-06 시트에 적은 값 */
    fun changeDraft(draft: MedicationDraft) {
        mutableUiState.update { state ->
            state.copy(editing = state.editing?.let { it.copy(sheet = it.sheet.copy(draft = draft)) })
        }
    }

    /** 04-06을 닫음, 저장된 약은 그대로 */
    fun closeSheet() {
        mutableUiState.update { it.copy(editing = null) }
    }

    /** 04-06의 [약 수정하기], 그 약만 바로 저장하고 시트를 닫음, 고친 것이 없으면 저장 없이 닫고 이미 삭제된 약이면 안내 팝업 */
    fun confirmMedication() {
        val state = mutableUiState.value
        val editing = state.editing ?: return
        if (state.isSaving || !editing.sheet.draft.isComplete) return
        if (!editing.sheet.hasChanges) {
            closeSheet()
            return
        }
        mutableUiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = medicationBundleRepository.updateMedication(editing.medicationId, editing.sheet.draft.toInput())
            if (result is ApiResult.Success) {
                mutableUiState.update { current ->
                    val bundles =
                        current.bundles.map { bundle ->
                            bundle.copy(medications = bundle.medications.map { if (it.id == result.data.id) result.data else it })
                        }
                    current.copy(
                        bundles = bundles,
                        editing = null,
                        isSaving = false,
                        notificationAskedBundleId = newlyAskingBundleId(before = current.bundles, after = bundles),
                    )
                }
                restartLoadingAfterSave()
            } else if (result.isNotFound) {
                mutableUiState.update { it.copy(isSaving = false, missing = MissingMedication.MEDICATION) }
            } else {
                mutableUiState.update { it.copy(isSaving = false) }
                eventChannel.send(MedicationListEvent.SaveFailed)
            }
        }
    }

    /**
     * 복약 알림 팝업의 [받을게요], 그 약봉투의 알림을 켜서 저장하고 닫음, 이미 삭제된 약봉투면 안내 팝업으로 바꿈
     * 묶음 전체를 저장하므로, 다른 기기에서 고친 내용이 되돌아가지 않도록 최신 내용을 먼저 조회
     */
    fun enableNotification() {
        val state = mutableUiState.value
        val bundleId = state.notificationAskedBundleId ?: return
        if (state.isSaving) return
        mutableUiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val latest = medicationBundleRepository.getBundle(bundleId)
            val result =
                if (latest is ApiResult.Success) {
                    medicationBundleRepository.updateBundle(bundleId, latest.data.toNotifiedInput())
                } else {
                    latest
                }
            if (result is ApiResult.Success) {
                mutableUiState.update { current ->
                    current.copy(
                        bundles = current.bundles.map { if (it.id == result.data.id) result.data else it },
                        isSaving = false,
                        notificationAskedBundleId = null,
                    )
                }
                restartLoadingAfterSave()
            } else if (result.isNotFound) {
                mutableUiState.update {
                    it.copy(isSaving = false, notificationAskedBundleId = null, missing = MissingMedication.BUNDLE)
                }
            } else {
                mutableUiState.update { it.copy(isSaving = false) }
                eventChannel.send(MedicationListEvent.NotificationSaveFailed)
            }
        }
    }

    /** 복약 알림 팝업의 [안 받을게요]나 닫기, 알림 없이 저장된 그대로 둠 */
    fun dismissNotificationDialog() {
        mutableUiState.update { if (it.isSaving) it else it.copy(notificationAskedBundleId = null) }
    }

    /** 이미 삭제된 약 안내 팝업의 [확인]이나 바깥, 열려 있던 시트를 닫고 목록을 다시 조회 */
    fun confirmMissing() {
        mutableUiState.update { it.copy(missing = null, editing = null) }
        refresh()
    }

    // 저장 전에 시작한 조회는 저장한 내용을 옛 값으로 되돌릴 수 있어 멈추고 다시 조회
    private fun restartLoadingAfterSave() {
        if (loadJob?.isActive == true) refresh()
    }

    private suspend fun fetchBundles(): Boolean {
        val result = medicationBundleRepository.getBundles()
        if (result !is ApiResult.Success) return false
        mutableUiState.update { it.copy(loadState = LoadState.Loaded, bundles = result.data) }
        return true
    }
}

/** 필요할 때 먹는 약만 있어 알림을 묻지 않던 약봉투 가운데, 매일 먹는 약이 생겨 물어야 하는 것 */
private fun newlyAskingBundleId(
    before: List<MedicationBundle>,
    after: List<MedicationBundle>,
): String? {
    val askedIds = before.filter { it.asksNotification }.map { it.id }
    return after.find { it.asksNotification && it.id !in askedIds }?.id
}

private val MedicationBundle.asksNotification: Boolean
    get() = asksMedicationNotification(medications.map { it.toInput() })

private fun MedicationBundle.toNotifiedInput(): MedicationBundleInput =
    MedicationBundleInput(
        name = name,
        startDate = startDate,
        isNotificationEnabled = true,
        medications = medications.map { it.toInput() },
    )
