package com.itdam.app.feature.visit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.BloodSugarTiming
import com.itdam.app.domain.model.VisitMemo
import com.itdam.app.domain.model.VisitMemoNote
import com.itdam.app.domain.repository.VisitRepository
import com.itdam.app.domain.rule.VisitMemoLimits
import com.itdam.app.domain.rule.removesMemoItemRow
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
 */
internal class CheatSheetViewModel(
    private val visitId: String,
    isWritingAhead: Boolean,
    private val visitRepository: VisitRepository,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(CheatSheetUiState(isWritingAhead = isWritingAhead))
    val uiState: StateFlow<CheatSheetUiState> = mutableUiState.asStateFlow()

    private val eventChannel = Channel<CheatSheetEvent>(Channel.BUFFERED)
    val events: Flow<CheatSheetEvent> = eventChannel.receiveAsFlow()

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
            if (scheduleResult is ApiResult.Success && memoResult is ApiResult.Success) {
                mutableUiState.update {
                    it
                        .copy(hospitalText = scheduleResult.data.hospitalText, disease = scheduleResult.data.disease, isLoading = false)
                        .filledWith(memoResult.data)
                }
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
        val limited = text.filterNot { it == LINE_BREAK }.take(VisitMemoLimits.ITEM_MAX_LENGTH)
        mutableUiState.update { state ->
            when (target.section) {
                MemoSection.QUESTION -> state.copy(questions = state.questions.replaced(target.index) { limited })
                MemoSection.NOTE -> state.copy(notes = state.notes.replaced(target.index) { it.copy(text = limited) })
            }
        }
    }

    /** [+ 추가하기], 구역 맨 아래에 빈 칸을 더하고 그 칸에 입력 커서를 둠 */
    fun addItem(section: MemoSection) {
        mutableUiState.update { state ->
            when (section) {
                MemoSection.QUESTION -> {
                    if (!state.canAddQuestion) return@update state
                    state.copy(questions = state.questions + "", focusTarget = MemoItemTarget(section, state.questions.size))
                }

                MemoSection.NOTE -> {
                    if (!state.canAddNote) return@update state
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
        mutableUiState.update { state ->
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

    fun changeSystolic(text: String) {
        mutableUiState.update { it.copy(systolicText = text.digitsUpTo(VisitMemoLimits.SYSTOLIC_MAX)) }
    }

    fun changeDiastolic(text: String) {
        mutableUiState.update { it.copy(diastolicText = text.digitsUpTo(VisitMemoLimits.DIASTOLIC_MAX)) }
    }

    fun changeBloodSugar(text: String) {
        mutableUiState.update { it.copy(bloodSugarText = text.digitsUpTo(VisitMemoLimits.BLOOD_SUGAR_MAX)) }
    }

    /** 공복 / 식후 칩, 고른 칩을 다시 누르면 해제 */
    fun toggleBloodSugarTiming(timing: BloodSugarTiming) {
        mutableUiState.update { it.copy(bloodSugarTiming = if (it.bloodSugarTiming == timing) null else timing) }
    }

    /** [뒤로] · [×], 저장하지 않은 입력이 있으면 팝업을 띄우고 참을 돌려줌 */
    fun requestLeave(target: CheatSheetLeaveTarget): Boolean {
        if (!mutableUiState.value.hasUnsavedChanges) return false
        mutableUiState.update { it.copy(leaveTarget = target) }
        return true
    }

    fun dismissLeaveDialog() {
        mutableUiState.update { it.copy(leaveTarget = null) }
    }

    /** [저장하기], 화면에 남은 질문 · 메모 · 수치를 한 번에 저장 */
    fun save() {
        val state = mutableUiState.value
        if (!state.canSave) return
        mutableUiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val event =
                when (visitRepository.saveVisitMemo(visitId, state.editedMemo)) {
                    is ApiResult.Success -> CheatSheetEvent.Saved
                    else -> CheatSheetEvent.SaveFailed
                }
            mutableUiState.update { it.copy(isSaving = false) }
            eventChannel.send(event)
        }
    }
}

/** 불러온 값으로 칸을 채움, 저장한 항목이 없는 구역은 빈 칸 하나 (화면정의서 03-05) */
private fun CheatSheetUiState.filledWith(memo: VisitMemo): CheatSheetUiState =
    copy(
        memo = memo,
        questions = memo.questions.ifEmpty { listOf("") },
        notes = memo.notes.ifEmpty { listOf(VisitMemoNote("")) },
        systolicText =
            memo.bloodPressure
                ?.systolic
                ?.toString()
                .orEmpty(),
        diastolicText =
            memo.bloodPressure
                ?.diastolic
                ?.toString()
                .orEmpty(),
        bloodSugarText =
            memo.bloodSugar
                ?.value
                ?.toString()
                .orEmpty(),
        bloodSugarTiming = memo.bloodSugar?.timing,
    )

private fun <T> List<T>.replaced(
    index: Int,
    transform: (T) -> T,
): List<T> = mapIndexed { i, item -> if (i == index) transform(item) else item }

private const val LINE_BREAK = '\n'

/** 숫자만 남기고 [max]의 자릿수까지만 받음 */
private fun String.digitsUpTo(max: Int): String = filter { it.isDigit() }.take(max.toString().length)
