package com.itdam.app.feature.questionnaire

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.repository.QuestionnaireRepository
import com.itdam.app.domain.rule.QuestionnaireLimits
import com.itdam.app.domain.rule.QuestionnaireStatusLoader
import com.itdam.app.domain.rule.isSameDiseaseName
import com.itdam.app.domain.rule.limitedInput
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 01-05 진단받은 병, 있나요 답과 병 고르기, 직접 입력, [다음으로] · [건너뛰기] 저장 처리 */
internal class DiagnosedDiseaseViewModel(
    private val questionnaireRepository: QuestionnaireRepository,
    private val statusLoader: QuestionnaireStatusLoader,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(DiagnosedDiseaseUiState())
    val uiState: StateFlow<DiagnosedDiseaseUiState> = mutableUiState.asStateFlow()

    private val eventChannel = Channel<DiagnosedDiseaseEvent>(Channel.BUFFERED)
    val events: Flow<DiagnosedDiseaseEvent> = eventChannel.receiveAsFlow()

    private var isStarted = false

    /** 화면에 처음 들어올 때 한 번, 처음 작성이어도 앞서 저장한 답이 있으면 불러옴 */
    fun start() {
        if (isStarted) return
        isStarted = true
        load()
    }

    /** 병명 목록과 적어 둔 답 조회, 불러오지 못하면 다시 시도 화면 */
    fun load() {
        mutableUiState.update { it.copy(loadState = LoadState.Loading) }
        viewModelScope.launch {
            val presetDiseases = questionnaireRepository.getDiseaseNames()
            val diagnosed = questionnaireRepository.getDiagnosedDiseases()
            if (presetDiseases !is ApiResult.Success || diagnosed !is ApiResult.Success) {
                mutableUiState.update { it.copy(loadState = LoadState.LoadFailed) }
                return@launch
            }
            val names = diagnosed.data.records.map { it.diseaseName }
            val answer =
                DiagnosedDiseaseAnswer(
                    presence = diagnosed.data.presence.toInitialPresence(),
                    customDiseases = names.filterNot { it in presetDiseases.data },
                    selectedDiseases = names.toSet(),
                )
            mutableUiState.update {
                it.copy(
                    loadState = LoadState.Loaded,
                    presetDiseases = presetDiseases.data,
                    answer = answer,
                    savedAnswer = answer,
                )
            }
        }
    }

    /** [있어요] · [없어요], [없어요]면 병 목록을 숨기고 고른 병은 저장할 때 비움 */
    fun selectPresence(presence: PresenceAnswer) {
        updateInput { it.copy(answer = it.answer.copy(presence = presence)) }
    }

    /** 병 칩, 누를 때마다 선택과 해제가 바뀜 */
    fun toggleDisease(name: String) {
        updateInput { state ->
            val selected = state.answer.selectedDiseases
            val next = if (name in selected) selected - name else selected + name
            state.copy(answer = state.answer.copy(selectedDiseases = next))
        }
    }

    /** 칩 목록 끝의 [+], 병명 직접 입력 시트를 엶 */
    fun openAddSheet() {
        updateInput { it.copy(isAddSheetOpen = true, newDiseaseName = "") }
    }

    /** 직접 입력 시트의 병명 칸 입력, 최대 글자 수를 넘는 글자는 받지 않음 */
    fun changeNewDiseaseName(name: String) {
        updateInput { it.copy(newDiseaseName = limitedInput(it.newDiseaseName, name, QuestionnaireLimits.DISEASE_NAME_MAX_LENGTH)) }
    }

    /** [닫기]나 바깥, 추가하지 않고 닫음 */
    fun closeAddSheet() {
        mutableUiState.update { it.copy(isAddSheetOpen = false, newDiseaseName = "") }
    }

    /**
     * [추가하기], 적은 병명을 칩으로 더해 고른 상태로 두고 시트를 닫음
     * 이미 있는 이름이면 새 칩을 만들지 않고 그 칩을 고름, 띄어쓰기만 달라도 같은 이름으로 봄
     */
    fun addDisease() {
        updateInput { state ->
            val name = state.newDiseaseName.trim()
            if (name.isEmpty()) return@updateInput state
            val existing = state.diseaseOptions.firstOrNull { isSameDiseaseName(it, name) }
            val custom = if (existing == null) state.answer.customDiseases + name else state.answer.customDiseases
            state.copy(
                answer =
                    state.answer.copy(
                        customDiseases = custom,
                        selectedDiseases = state.answer.selectedDiseases + (existing ?: name),
                    ),
                isAddSheetOpen = false,
                newDiseaseName = "",
            )
        }
    }

    /** [다음으로], 있나요 답과 고른 병을 칩 순서대로 저장, 나가기 확인 팝업이 열려 있으면 저장하지 않음 */
    fun goNext() {
        val state = mutableUiState.value
        if (!state.canGoNext || state.isLeaveDialogOpen) return
        val presence = state.answer.presence ?: return
        val diseaseNames =
            if (presence == PresenceAnswer.YES) state.diseaseOptions.filter { it in state.answer.selectedDiseases } else emptyList()
        mutableUiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val event =
                when (questionnaireRepository.saveDiagnosedDiseases(presence, diseaseNames)) {
                    is ApiResult.Success -> {
                        mutableUiState.update { it.copy(savedAnswer = it.answer) }
                        if (presence == PresenceAnswer.YES) DiagnosedDiseaseEvent.GoToRecords else DiagnosedDiseaseEvent.Finished
                    }

                    else -> {
                        DiagnosedDiseaseEvent.SaveFailed
                    }
                }
            mutableUiState.update { it.copy(isSaving = false) }
            eventChannel.send(event)
        }
    }

    /** [건너뛰기], 건너뜀으로 저장하고 뒤 번호의 미응답 항목을 찾음, 나가기 확인 팝업이 열려 있으면 저장하지 않음 */
    fun skip() {
        val state = mutableUiState.value
        if (state.isSaving || state.isLeaveDialogOpen) return
        mutableUiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result =
                statusLoader.skipAndFindLaterItem(QuestionnaireItem.DIAGNOSED_DISEASE) {
                    questionnaireRepository.saveDiagnosedDiseases(PresenceAnswer.SKIPPED, emptyList())
                }
            val event =
                when (result) {
                    is ApiResult.Success -> DiagnosedDiseaseEvent.Skipped(result.data)
                    else -> DiagnosedDiseaseEvent.SaveFailed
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

    /** 나가기 확인 팝업의 [취소]나 바깥, 팝업만 닫고 입력 유지 */
    fun dismissLeaveDialog() {
        mutableUiState.update { it.copy(isLeaveDialogOpen = false) }
    }

    // 저장 중에 고친 값은 저장되지 않으므로, 저장이나 건너뛰기가 끝날 때까지 입력을 받지 않음
    private fun updateInput(change: (DiagnosedDiseaseUiState) -> DiagnosedDiseaseUiState) {
        mutableUiState.update { state -> if (state.isSaving) state else change(state) }
    }
}
