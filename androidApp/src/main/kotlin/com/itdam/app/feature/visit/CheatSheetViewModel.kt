package com.itdam.app.feature.visit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.result.isNotFound
import com.itdam.app.domain.model.InputDraftKey
import com.itdam.app.domain.model.VisitMemo
import com.itdam.app.domain.model.VisitMemoDraft
import com.itdam.app.domain.model.VisitMemoInput
import com.itdam.app.domain.model.VisitMemoNote
import com.itdam.app.domain.repository.VisitRepository
import com.itdam.app.domain.rule.VisitMemoLimits
import com.itdam.app.domain.rule.limitedInput
import com.itdam.app.domain.rule.removesMemoItemRow
import com.itdam.app.domain.rule.resumedFrom
import com.itdam.app.feature.draft.InputDraftSaver
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 03-05 커닝페이퍼, 진료 하나의 일정과 질문 · 메모 · 수치를 불러옴
 * 진료 중 상태로 열면 진료 시작을 기록하고, 미리 적는 상태는 칸마다 고친 값을 [저장하기]로 한 번에 저장
 * 미리 적는 상태에서 저장하기 전에 적던 내용은 기기에 남겨 두고, 다시 열면 저장된 값보다 먼저 보여 줌
 */
internal class CheatSheetViewModel(
    private val visitId: String,
    isWritingAhead: Boolean,
    private val visitRepository: VisitRepository,
    private val inputDraftSaver: InputDraftSaver,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(CheatSheetUiState(isWritingAhead = isWritingAhead))
    val uiState: StateFlow<CheatSheetUiState> = mutableUiState.asStateFlow()

    private val eventChannel = Channel<CheatSheetEvent>(Channel.BUFFERED)
    val events: Flow<CheatSheetEvent> = eventChannel.receiveAsFlow()

    private var vitalsRefresh: Job? = null
    private val draftKey = InputDraftKey.Memo(visitId)

    // 고친 칸을 가리도록 적던 내용과 함께 남기는, 불러온 값 그대로의 칸
    private var loadedInput = mutableUiState.value.toInput()

    init {
        if (!isWritingAhead) {
            // 화면정의서 03-05: 진료 시작 · 맞아요 · 03-04 오늘 진료로 들어오면 진료 시작을 기록
            // 기록은 화면 내용과 상관없어 실패해도 화면은 그대로 보여 줌
            viewModelScope.launch { visitRepository.startVisit(visitId) }
        }
        load()
    }

    /** 진료 일정과 질문 · 메모 · 수치 조회, 불러오기 실패 뒤 [다시 시도]도 이 함수 */
    fun load() {
        mutableUiState.update { it.copy(isLoading = true, isLoadFailed = false) }
        viewModelScope.launch {
            val schedule = async { visitRepository.getVisitSchedule(visitId) }
            val memo = async { visitRepository.getVisitMemo(visitId) }
            val scheduleResult = schedule.await()
            val memoResult = memo.await()
            if (scheduleResult.isNotFound || memoResult.isNotFound) {
                showMissing()
            } else if (scheduleResult is ApiResult.Success && memoResult is ApiResult.Success) {
                val draft = if (mutableUiState.value.isWritingAhead) inputDraftSaver.getDraft(draftKey) as? VisitMemoDraft else null
                val filled =
                    mutableUiState.value
                        .copy(hospitalText = scheduleResult.data.hospitalText, disease = scheduleResult.data.disease, isLoading = false)
                        .filledWith(memoResult.data)
                loadedInput = filled.toInput()
                mutableUiState.value = filled.restoredWith(draft)
                // 저장된 값과 같으면 더 남길 것이 없음
                if (draft != null && !mutableUiState.value.isDraftRestored) inputDraftSaver.delete(draftKey)
            } else {
                mutableUiState.update { it.copy(isLoading = false, isLoadFailed = true) }
            }
        }
    }

    /** 칸의 글을 고침, 항목은 한 줄 글이라 줄바꿈은 받지 않고 한도 글자 수까지만 받음 */
    fun changeItem(
        target: MemoItemTarget,
        text: String,
    ) {
        val singleLine = text.filterNot { it == LINE_BREAK }
        updateInput { state ->
            when (target.section) {
                MemoSection.QUESTION -> {
                    state.copy(
                        questions =
                            state.questions.replaced(target.index) {
                                limitedInput(it, singleLine, VisitMemoLimits.ITEM_MAX_LENGTH)
                            },
                    )
                }

                MemoSection.NOTE -> {
                    state.copy(
                        notes =
                            state.notes.replaced(target.index) {
                                it.copy(text = limitedInput(it.text, singleLine, VisitMemoLimits.ITEM_MAX_LENGTH))
                            },
                    )
                }
            }
        }
    }

    /** [+ 추가하기], 구역 맨 아래에 빈 칸을 더하고 그 칸에 입력 커서를 둠 */
    fun addItem(section: MemoSection) {
        updateInput { state ->
            when (section) {
                MemoSection.QUESTION -> {
                    if (!state.canAddQuestion) return@updateInput state
                    state.copy(questions = state.questions + "", focusTarget = MemoItemTarget(section, state.questions.size))
                }

                MemoSection.NOTE -> {
                    if (!state.canAddNote) return@updateInput state
                    state.copy(notes = state.notes + VisitMemoNote(""), focusTarget = MemoItemTarget(section, state.notes.size))
                }
            }
        }
    }

    /** 새 칸에 입력 커서를 둔 뒤 호출 */
    fun consumeFocusTarget() {
        mutableUiState.update { it.copy(focusTarget = null) }
    }

    /** 칸 안 ⓧ, 칸이 둘 이상이면 칸을 지우고 하나만 남았으면 글만 지움 */
    fun clearItem(target: MemoItemTarget) {
        updateInput { state ->
            when (target.section) {
                MemoSection.QUESTION -> {
                    val questions =
                        if (removesMemoItemRow(state.questions.size)) {
                            state.questions.filterIndexed { index, _ -> index != target.index }
                        } else {
                            listOf("")
                        }
                    state.copy(questions = questions)
                }

                MemoSection.NOTE -> {
                    val notes =
                        if (removesMemoItemRow(state.notes.size)) {
                            state.notes.filterIndexed { index, _ -> index != target.index }
                        } else {
                            listOf(VisitMemoNote(""))
                        }
                    state.copy(notes = notes)
                }
            }
        }
    }

    /** 혈압 · 혈당 칸을 고침 */
    fun changeVitals(change: (VitalsInput) -> VitalsInput) {
        updateInput { it.copy(vitals = change(it.vitals)) }
    }

    /**
     * [뒤로] · [×], 저장하지 않은 입력이 있으면 팝업을 띄우고 참을 돌려줌
     * 저장 중에 나가면 저장이 취소될 수 있어, 팝업 없이 참을 돌려주고 화면에 머묾
     */
    fun requestLeave(target: CheatSheetLeaveTarget): Boolean {
        val state = mutableUiState.value
        if (state.isSaving) return true
        if (!state.hasUnsavedChanges) return false
        mutableUiState.update { it.copy(leaveTarget = target) }
        return true
    }

    /** 나가기 확인 팝업의 [나가기], 적던 내용을 버림 */
    fun confirmLeave() {
        dismissLeaveDialog()
        inputDraftSaver.delete(draftKey)
    }

    fun dismissLeaveDialog() {
        mutableUiState.update { it.copy(leaveTarget = null) }
    }

    /** 이미 삭제된 진료 안내 팝업을 닫음, 이어서 들어온 화면으로 돌아감 */
    fun dismissMissingDialog() {
        mutableUiState.update { it.copy(isMissingDialogOpen = false) }
    }

    // 저장 중에 고친 값은 저장되지 않으므로, 저장이 끝날 때까지 입력을 받지 않음
    private fun updateInput(change: (CheatSheetUiState) -> CheatSheetUiState) {
        mutableUiState.update { state -> if (state.isSaving) state else change(state) }
        val state = mutableUiState.value
        if (state.isSaving) return
        if (state.hasUnsavedChanges) {
            inputDraftSaver.save(
                VisitMemoDraft(visitId = visitId, input = state.toInput(), loaded = loadedInput),
            )
        } else {
            inputDraftSaver.delete(draftKey)
        }
    }

    private fun showMissing() {
        inputDraftSaver.deleteVisit(visitId)
        mutableUiState.update { it.copy(isMissingDialogOpen = true) }
    }

    /** [저장하기], 화면에 남은 질문 · 메모 · 수치를 한 번에 저장, 나가기 확인 팝업이 열려 있으면 저장하지 않음 */
    fun save() {
        val state = mutableUiState.value
        if (!state.canSave || state.leaveTarget != null) return
        vitalsRefresh?.cancel()
        mutableUiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = visitRepository.saveVisitMemo(visitId, state.editedMemo)
            if (result.isNotFound) {
                showMissing()
                return@launch
            }
            val event = if (result is ApiResult.Success) CheatSheetEvent.Saved else CheatSheetEvent.SaveFailed
            if (event == CheatSheetEvent.Saved) inputDraftSaver.delete(draftKey)
            // 성공하면 화면을 떠날 때까지 저장 중으로 두어 두 번 저장되지 않게 함
            if (event == CheatSheetEvent.SaveFailed) mutableUiState.update { it.copy(isSaving = false) }
            eventChannel.send(event)
            if (event == CheatSheetEvent.SaveFailed) refreshSavedVitals()
        }
    }

    /** 저장에 실패해도 수치는 저장됐을 수 있어, 비울 수 있는지 판단하는 저장된 수치를 다시 읽음. 읽지 못하면 그대로 둠 */
    private fun refreshSavedVitals() {
        vitalsRefresh =
            viewModelScope.launch {
                val memo = visitRepository.getVisitMemo(visitId).getOrNull() ?: return@launch
                mutableUiState.update { it.copy(memo = it.memo.copy(bloodPressure = memo.bloodPressure, bloodSugar = memo.bloodSugar)) }
            }
    }
}

/** 불러온 값으로 칸을 채움, 저장한 항목이 없는 구역은 빈 칸 하나 (화면정의서 03-05) */
private fun CheatSheetUiState.filledWith(memo: VisitMemo): CheatSheetUiState =
    copy(
        memo = memo,
        questions = memo.questions.ifEmpty { listOf("") },
        notes = memo.notes.ifEmpty { listOf(VisitMemoNote("")) },
        vitals = vitalsInputOf(memo.bloodPressure, memo.bloodSugar),
    )

/** 적던 내용 가운데 직접 고친 칸을 채움, 없거나 저장된 값과 같으면 그대로 */
private fun CheatSheetUiState.restoredWith(draft: VisitMemoDraft?): CheatSheetUiState {
    val input = draft?.resumedFrom(current = toInput(), disease = disease) ?: return this
    val restored = copy(questions = input.questions, notes = input.notes, vitals = input.vitals.toInput(), isDraftRestored = true)
    return if (restored.hasUnsavedChanges) restored else this
}

private fun CheatSheetUiState.toInput(): VisitMemoInput = VisitMemoInput(questions = questions, notes = notes, vitals = vitals.toDraft())

private fun <T> List<T>.replaced(
    index: Int,
    transform: (T) -> T,
): List<T> = mapIndexed { i, item -> if (i == index) transform(item) else item }

private const val LINE_BREAK = '\n'
