package com.itdam.app.feature.questionnaire

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.model.RecordAnswer
import com.itdam.app.domain.model.RecordPeriod
import com.itdam.app.domain.rule.QuestionnaireStatusLoader
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 01-07 ~ 01-10 공통, 있나요 답과 기록 카드 추가 · 수정 · 삭제, [다음으로] · [건너뛰기] 저장 처리
 * 화면마다 [item]과 답 조회 · 저장, 기록과 입력 값 사이의 변환만 다름
 */
internal abstract class RecordAnswerViewModel<T>(
    private val item: QuestionnaireItem,
    private val statusLoader: QuestionnaireStatusLoader,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(RecordAnswerUiState())
    val uiState: StateFlow<RecordAnswerUiState> = mutableUiState.asStateFlow()

    private val eventChannel = Channel<RecordAnswerEvent>(Channel.BUFFERED)
    val events: Flow<RecordAnswerEvent> = eventChannel.receiveAsFlow()

    private var isStarted = false

    /** 이 화면의 답 조회 */
    protected abstract suspend fun loadAnswer(): ApiResult<RecordAnswer<T>>

    /** 이 화면의 답 저장, 저장된 기록의 id가 붙은 답을 돌려받음 */
    protected abstract suspend fun saveAnswer(answer: RecordAnswer<T>): ApiResult<RecordAnswer<T>>

    /** 저장된 기록을 카드와 입력 칸에 보여 줄 값으로 바꿈 */
    protected abstract fun T.toDraft(): RecordDraft

    /** 카드의 값을 저장할 기록으로 바꿈, 비워 둔 칸은 없음으로 저장 */
    protected abstract fun RecordDraft.toRecord(): T

    /** 칸마다 [previous]에서 새로 넣은 글자 가운데 최대 글자 수를 넘는 글자를 뺌 */
    protected abstract fun RecordDraft.limited(previous: RecordDraft): RecordDraft

    /** 연도 고르기 시트의 연도, 연도 칸이 없는 화면은 빈 목록 */
    protected open suspend fun loadYears(): ApiResult<List<Int>> = ApiResult.Success(emptyList())

    /** 화면에 처음 들어올 때 한 번, 처음 작성이어도 앞서 저장한 답이 있으면 불러옴 */
    fun start() {
        if (isStarted) return
        isStarted = true
        load()
    }

    /** 연도 목록과 적어 둔 답 조회, 불러오지 못하면 다시 시도 화면 */
    fun load() {
        mutableUiState.update { it.copy(loadState = LoadState.Loading) }
        viewModelScope.launch {
            val years = loadYears()
            val answer = loadAnswer()
            if (years !is ApiResult.Success || answer !is ApiResult.Success) {
                mutableUiState.update { it.copy(loadState = LoadState.LoadFailed) }
                return@launch
            }
            val presence = answer.data.presence.toInitialPresence()
            val records = answer.data.records.map { it.toDraft() }
            mutableUiState.update {
                it.copy(
                    loadState = LoadState.Loaded,
                    presence = presence,
                    records = records,
                    savedPresence = presence,
                    savedRecords = records,
                    years = years.data,
                )
            }
        }
    }

    /** [있어요] · [없어요], [없어요]면 기록을 숨기고 저장할 때 비움 */
    fun selectPresence(presence: PresenceAnswer) {
        updateInput { it.copy(presence = presence) }
    }

    /** 아래 새 기록 칸 입력, 최대 글자 수를 넘는 글자는 받지 않음 */
    fun changeNewDraft(draft: RecordDraft) {
        updateInput { it.copy(newDraft = draft.limited(it.newDraft)) }
    }

    /** [기록 추가], 적은 값을 카드로 접고 빈 칸을 다시 보여 줌 */
    fun addRecord() {
        updateInput { state ->
            if (!state.newDraft.isFilled) return@updateInput state
            state.copy(records = state.records + state.newDraft.trimmed(), newDraft = RecordDraft())
        }
    }

    /** 카드의 [수정하기], 펼친 카드가 없을 때만 적어 둔 값을 채워 펼침 */
    fun startEdit(index: Int) {
        updateInput { state ->
            val record = state.records.getOrNull(index)
            if (!state.canStartEdit || record == null) return@updateInput state
            state.copy(editingIndex = index, editingDraft = record)
        }
    }

    /** 펼친 카드 입력, 최대 글자 수를 넘는 글자는 받지 않음 */
    fun changeEditingDraft(draft: RecordDraft) {
        updateInput { it.copy(editingDraft = draft.limited(it.editingDraft)) }
    }

    /** 펼친 카드의 [취소], 고친 값을 버리고 접음 */
    fun cancelEdit() {
        updateInput { it.copy(editingIndex = null, editingDraft = RecordDraft()) }
    }

    /** 펼친 카드의 [수정 완료], 고친 값을 카드에 반영하고 접음 */
    fun finishEdit() {
        updateInput { state ->
            val index = state.editingIndex ?: return@updateInput state
            if (!state.editingDraft.isFilled) return@updateInput state
            val records = state.records.toMutableList().apply { set(index, state.editingDraft.trimmed()) }
            state.copy(records = records, editingIndex = null, editingDraft = RecordDraft())
        }
    }

    /** 펼친 카드의 [삭제하기], 삭제 확인 팝업을 띄움 */
    fun requestDelete() {
        updateInput { it.copy(deletingIndex = it.editingIndex) }
    }

    /** 삭제 확인 팝업의 [삭제], 카드를 지우고 팝업을 닫음 */
    fun confirmDelete() {
        updateInput { state ->
            val index = state.deletingIndex ?: return@updateInput state
            state.copy(
                records = state.records.filterIndexed { i, _ -> i != index },
                deletingIndex = null,
                editingIndex = null,
                editingDraft = RecordDraft(),
            )
        }
    }

    /** 삭제 확인 팝업의 [취소]나 바깥, 팝업만 닫고 카드는 펼친 채 둠 */
    fun dismissDelete() {
        mutableUiState.update { it.copy(deletingIndex = null) }
    }

    /** 연도 칸, 연도 고르기 시트를 엶 */
    fun openPeriodPicker(target: PeriodTarget) {
        updateInput { it.copy(periodTarget = target) }
    }

    /** 연도 고르기 시트의 [닫기]나 바깥, 고르지 않고 닫음 */
    fun closePeriodPicker() {
        mutableUiState.update { it.copy(periodTarget = null) }
    }

    /** 연도 고르기 시트에서 고른 값을 연 칸에 넣고 닫음 */
    fun selectPeriod(period: RecordPeriod) {
        updateInput { state ->
            when (state.periodTarget) {
                PeriodTarget.NEW -> state.copy(newDraft = state.newDraft.copy(period = period), periodTarget = null)
                PeriodTarget.EDITING -> state.copy(editingDraft = state.editingDraft.copy(period = period), periodTarget = null)
                null -> state
            }
        }
    }

    /**
     * [다음으로], 있나요 답과 카드의 기록 저장
     * 추가하지 않은 입력과 펼친 카드에서 고친 값은 저장하지 않음
     * 확인 팝업이 열려 있으면 저장하지 않음
     */
    fun goNext() {
        val state = mutableUiState.value
        if (!state.canGoNext || state.isAnyDialogOpen) return
        val presence = state.presence ?: return
        val records = if (presence == PresenceAnswer.YES) state.records.map { it.toRecord() } else emptyList()
        mutableUiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val event =
                when (val result = saveAnswer(RecordAnswer(presence, records))) {
                    is ApiResult.Success -> {
                        mutableUiState.update {
                            val savedRecords = it.recordsAfterSave(result.data)
                            it.copy(
                                savedPresence = it.presence,
                                records = savedRecords,
                                savedRecords = savedRecords,
                                newDraft = RecordDraft(),
                                editingIndex = null,
                                editingDraft = RecordDraft(),
                            )
                        }
                        RecordAnswerEvent.Saved
                    }

                    else -> {
                        RecordAnswerEvent.SaveFailed
                    }
                }
            mutableUiState.update { it.copy(isSaving = false) }
            eventChannel.send(event)
        }
    }

    /** [건너뛰기], 이 화면의 답을 건너뜀으로 저장하고 뒤 번호의 미응답 항목을 찾음, 확인 팝업이 열려 있으면 저장하지 않음 */
    fun skip() {
        val state = mutableUiState.value
        if (state.isSaving || state.isAnyDialogOpen) return
        mutableUiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = statusLoader.skipAndFindLaterItem(item) { saveAnswer(RecordAnswer(PresenceAnswer.SKIPPED, emptyList())) }
            val event =
                when (result) {
                    is ApiResult.Success -> RecordAnswerEvent.Skipped(result.data)
                    else -> RecordAnswerEvent.SaveFailed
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

    /** 저장된 기록으로 카드를 맞춤, [없어요]로 저장하면 기록이 지워져 화면에 남은 카드는 새 기록으로 봄 */
    private fun RecordAnswerUiState.recordsAfterSave(saved: RecordAnswer<T>): List<RecordDraft> =
        if (presence == PresenceAnswer.YES) saved.records.map { it.toDraft() } else records.map { it.copy(id = null) }

    // 저장 중에 고친 값은 저장되지 않으므로, 저장이나 건너뛰기가 끝날 때까지 입력을 받지 않음
    private fun updateInput(change: (RecordAnswerUiState) -> RecordAnswerUiState) {
        mutableUiState.update { state -> if (state.isSaving) state else change(state) }
    }
}
