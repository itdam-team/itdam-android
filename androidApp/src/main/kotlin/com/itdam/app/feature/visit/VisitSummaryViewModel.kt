package com.itdam.app.feature.visit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.result.isNotFound
import com.itdam.app.core.result.isPastDate
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.today
import com.itdam.app.domain.model.InputDraftKey
import com.itdam.app.domain.model.MedicationChange
import com.itdam.app.domain.model.NextVisitAnswer
import com.itdam.app.domain.model.VisitSchedule
import com.itdam.app.domain.model.VisitSummary
import com.itdam.app.domain.model.VisitSummaryDraft
import com.itdam.app.domain.model.VisitSummaryInput
import com.itdam.app.domain.repository.VisitRepository
import com.itdam.app.domain.rule.VisitSummaryLimits
import com.itdam.app.domain.rule.asksToEndVisit
import com.itdam.app.domain.rule.isSelectableVisitDate
import com.itdam.app.domain.rule.limitedInput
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
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * 03-09 진료 요약, 수치 · 들은 설명 · 약 변경 여부 · 다음 예약 입력과 [저장하기] · [이 진료 기록 삭제] 처리
 * 저장한 요약을 다시 열면 값이 채워진 같은 화면
 * 저장하기 전에 적던 내용은 나가도 기기에 남겨 두고, 다시 열면 저장된 값보다 먼저 보여 줌
 */
internal class VisitSummaryViewModel(
    private val visitId: String,
    private val visitRepository: VisitRepository,
    private val timeProvider: TimeProvider,
    private val inputDraftSaver: InputDraftSaver,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(VisitSummaryUiState(today = timeProvider.today()))
    val uiState: StateFlow<VisitSummaryUiState> = mutableUiState.asStateFlow()

    private val eventChannel = Channel<VisitSummaryEvent>(Channel.BUFFERED)
    val events: Flow<VisitSummaryEvent> = eventChannel.receiveAsFlow()

    private var schedule: VisitSchedule? = null
    private var vitalsRefresh: Job? = null
    private val draftKey = InputDraftKey.Summary(visitId)

    // 고친 칸을 가리도록 적던 내용과 함께 남기는, 불러온 값 그대로의 칸
    private var loadedInput = mutableUiState.value.toInput()

    init {
        load()
    }

    /** 진료 일정과 수치 · 요약 조회, 불러오기 실패 뒤 [다시 시도]도 이 함수 */
    fun load() {
        mutableUiState.update { it.copy(isLoading = true, isLoadFailed = false) }
        viewModelScope.launch {
            val scheduleRequest = async { visitRepository.getVisitSchedule(visitId) }
            val summaryRequest = async { visitRepository.getVisitSummary(visitId) }
            val scheduleResult = scheduleRequest.await()
            val summaryResult = summaryRequest.await()
            if (scheduleResult.isNotFound || summaryResult.isNotFound) {
                showMissing()
            } else if (scheduleResult is ApiResult.Success && summaryResult is ApiResult.Success) {
                schedule = scheduleResult.data
                val draft = inputDraftSaver.getDraft(draftKey) as? VisitSummaryDraft
                val filled =
                    mutableUiState.value
                        .copy(
                            disease = scheduleResult.data.disease,
                            isLoading = false,
                        ).filledWith(summaryResult.data)
                loadedInput = filled.toInput()
                mutableUiState.value = filled.restoredWith(draft)
                // 저장된 값과 같으면 더 남길 것이 없음
                if (draft != null && !mutableUiState.value.isDraftRestored) inputDraftSaver.delete(draftKey)
            } else {
                mutableUiState.update { it.copy(isLoading = false, isLoadFailed = true) }
            }
        }
    }

    /** 혈압 · 혈당 칸을 고침 */
    fun changeVitals(change: (VitalsInput) -> VitalsInput) {
        updateInput { it.copy(vitals = change(it.vitals)) }
    }

    /** 들은 설명 칸 입력, 최대 글자 수를 넘는 글자는 받지 않음 */
    fun changeHeardExplanation(text: String) {
        updateInput { it.copy(heardExplanation = limitedInput(it.heardExplanation, text, VisitSummaryLimits.HEARD_EXPLANATION_MAX_LENGTH)) }
    }

    /** "약이 바뀌었나요?" 칩, 고른 칩을 다시 누르면 풀림 */
    fun toggleMedicationChange(change: MedicationChange) {
        updateInput { it.copy(medicationChange = if (it.medicationChange == change) null else change) }
    }

    /** 다음 예약 칩, 고른 칩을 다시 누르면 풀림 */
    fun toggleNextVisit(answer: NextVisitAnswer) {
        updateInput { it.copy(nextVisit = if (it.nextVisit == answer) null else answer, isTimeChipsOpen = false) }
    }

    /** 다음 예약 날짜 칸을 눌러 달력을 엶 */
    fun openCalendar() {
        updateInput { it.copy(isCalendarOpen = true) }
    }

    /** [닫기]나 바깥을 눌러 달력을 닫음, 날짜는 그대로 */
    fun closeCalendar() {
        mutableUiState.update { it.copy(isCalendarOpen = false) }
    }

    /** 달력의 [선택 완료], 오늘보다 과거 날짜는 넣지 않음 */
    fun selectNextVisitDate(date: LocalDate) {
        updateInput { state ->
            if (isSelectableVisitDate(date, state.today)) state.copy(nextVisitDate = date, isCalendarOpen = false) else state
        }
    }

    /** 다음 예약 시각 칸을 눌러 시간 칩을 펼치거나 접음 */
    fun toggleTimeChips() {
        updateInput { it.copy(isTimeChipsOpen = !it.isTimeChipsOpen) }
    }

    /** 시간 칩을 고르면 칩을 접음, 고른 칩을 다시 누르면 시각을 비움 */
    fun selectNextVisitTime(time: LocalTime) {
        updateInput { it.copy(nextVisitTime = if (it.nextVisitTime == time) null else time, isTimeChipsOpen = false) }
    }

    /** 검사 · 준비사항 칸 입력, 최대 글자 수를 넘는 글자는 받지 않음 */
    fun changeNextVisitPrepNote(text: String) {
        updateInput {
            it.copy(
                nextVisitPrepNote = limitedInput(it.nextVisitPrepNote, text, VisitSummaryLimits.NEXT_VISIT_PREP_NOTE_MAX_LENGTH),
            )
        }
    }

    /**
     * [저장하기], 오늘 진료의 요약을 처음 저장할 때는 "진료를 종료하시겠어요?"를 먼저 물음
     * 확인 팝업이 열려 있으면 저장하지 않음
     */
    fun requestSave() {
        val state = mutableUiState.value
        val visitDate = schedule?.date ?: return
        if (!state.canSave || state.isAnyDialogOpen) return
        if (asksToEndVisit(visitDate = visitDate, today = timeProvider.today(), isSummarySaved = state.saved.savedAt != null)) {
            mutableUiState.update { it.copy(isEndDialogOpen = true) }
        } else {
            save()
        }
    }

    /** 종료 확인 팝업의 [아니요]나 바깥, 팝업만 닫고 입력 유지 */
    fun dismissEndDialog() {
        mutableUiState.update { it.copy(isEndDialogOpen = false) }
    }

    /** 종료 확인 팝업의 [네], 요약과 수치를 저장 */
    fun confirmEnd() {
        dismissEndDialog()
        save()
    }

    private fun save() {
        val state = mutableUiState.value
        if (!state.canSave || state.isAnyDialogOpen) return
        submit(success = VisitSummaryEvent.Saved) { visitRepository.saveVisitSummary(visitId, state.editedSummary) }
    }

    /**
     * [뒤로] · [×], 적던 내용은 기기에 남으므로 묻지 않고 나감
     * 저장 · 삭제 중에 나가면 처리가 취소될 수 있어, 참을 돌려주고 화면에 머묾
     */
    fun requestLeave(): Boolean = mutableUiState.value.isSaving

    /** [이 진료 기록 삭제], 삭제 확인 팝업을 띄움 */
    fun requestDelete() {
        updateInput { it.copy(isDeleteDialogOpen = true) }
    }

    /** 삭제 확인 팝업의 [취소]나 바깥, 팝업만 닫음 */
    fun dismissDeleteDialog() {
        mutableUiState.update { it.copy(isDeleteDialogOpen = false) }
    }

    /** 삭제 확인 팝업의 [삭제], 진료를 지우면 질문 · 메모 · 수치 · 요약도 함께 지워짐 */
    fun delete() {
        dismissDeleteDialog()
        if (mutableUiState.value.isSaving) return
        submit(success = VisitSummaryEvent.Deleted) { visitRepository.deleteVisitSchedule(visitId) }
    }

    /** 이미 삭제된 진료 안내 팝업을 닫음, 이어서 들어온 화면으로 돌아감 */
    fun dismissMissingDialog() {
        mutableUiState.update { it.copy(isMissingDialogOpen = false) }
    }

    // 저장 중에 고친 값은 저장되지 않으므로, 저장이나 삭제가 끝날 때까지 입력을 받지 않음
    private fun updateInput(change: (VisitSummaryUiState) -> VisitSummaryUiState) {
        mutableUiState.update { state -> if (state.isSaving) state else change(state) }
        if (!mutableUiState.value.isSaving) keepDraft()
    }

    /** 저장된 값과 다르면 적던 내용을 기기에 남기고, 같아졌으면 지움 */
    private fun keepDraft() {
        val state = mutableUiState.value
        if (state.hasUnsavedChanges) {
            inputDraftSaver.save(
                VisitSummaryDraft(visitId = visitId, input = state.toInput(), loaded = loadedInput),
            )
        } else {
            inputDraftSaver.delete(draftKey)
        }
    }

    private fun showMissing() {
        inputDraftSaver.deleteVisit(visitId)
        mutableUiState.update { it.copy(isMissingDialogOpen = true) }
    }

    private fun submit(
        success: VisitSummaryEvent,
        request: suspend () -> ApiResult<Unit>,
    ) {
        vitalsRefresh?.cancel()
        mutableUiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = request()
            if (result.isNotFound) {
                showMissing()
                return@launch
            }
            val event =
                when {
                    result is ApiResult.Success -> success
                    result.isPastDate -> VisitSummaryEvent.NextVisitDatePassed
                    else -> VisitSummaryEvent.SaveFailed
                }
            when (event) {
                VisitSummaryEvent.Saved -> {
                    inputDraftSaver.delete(draftKey)
                }

                VisitSummaryEvent.Deleted -> {
                    inputDraftSaver.deleteVisit(visitId)
                }

                else -> {}
            }
            // 성공하면 화면을 떠날 때까지 저장 중으로 두어 두 번 저장되지 않게 함
            if (event != success) mutableUiState.update { it.copy(isSaving = false) }
            if (event == VisitSummaryEvent.NextVisitDatePassed) {
                // 자정을 넘겨 지난 날짜가 된 것이라, 달력의 오늘도 새로 맞춤
                mutableUiState.update { it.copy(nextVisitDate = null, today = timeProvider.today()) }
                keepDraft()
            }
            eventChannel.send(event)
            if (event != success) refreshSavedVitals()
        }
    }

    /** 저장에 실패해도 수치는 저장됐을 수 있어, 비울 수 있는지 판단하는 저장된 수치를 다시 읽음. 읽지 못하면 그대로 둠 */
    private fun refreshSavedVitals() {
        vitalsRefresh =
            viewModelScope.launch {
                val memo = visitRepository.getVisitMemo(visitId).getOrNull() ?: return@launch
                mutableUiState.update { it.copy(saved = it.saved.copy(bloodPressure = memo.bloodPressure, bloodSugar = memo.bloodSugar)) }
            }
    }
}

private fun VisitSummaryUiState.filledWith(summary: VisitSummary): VisitSummaryUiState =
    copy(
        saved = summary,
        vitals = vitalsInputOf(summary.bloodPressure, summary.bloodSugar),
        heardExplanation = summary.heardExplanation.orEmpty(),
        medicationChange = summary.medicationChange,
        nextVisit = summary.nextVisit,
        nextVisitDate = summary.nextVisitDate,
        nextVisitTime = summary.nextVisitTime,
        nextVisitPrepNote = summary.nextVisitPrepNote.orEmpty(),
    )

/** 적던 내용 가운데 직접 고친 칸을 채움, 없거나 저장된 값과 같으면 그대로, 고칠 수 없게 된 다음 예약과 지난 날짜는 채우지 않음 */
private fun VisitSummaryUiState.restoredWith(draft: VisitSummaryDraft?): VisitSummaryUiState {
    val input = draft?.resumedFrom(current = toInput(), disease = disease) ?: return this
    val withoutNextVisit =
        copy(
            vitals = input.vitals.toInput(),
            heardExplanation = input.heardExplanation,
            medicationChange = input.medicationChange,
            isDraftRestored = true,
        )
    val restored =
        if (canEditNextVisit) {
            withoutNextVisit.copy(
                nextVisit = input.nextVisit,
                nextVisitDate = input.nextVisitDate?.takeIf { isSelectableVisitDate(it, today) },
                nextVisitTime = input.nextVisitTime,
                nextVisitPrepNote = input.nextVisitPrepNote,
            )
        } else {
            withoutNextVisit
        }
    return if (restored.hasUnsavedChanges) restored else this
}

private fun VisitSummaryUiState.toInput(): VisitSummaryInput =
    VisitSummaryInput(
        vitals = vitals.toDraft(),
        heardExplanation = heardExplanation,
        medicationChange = medicationChange,
        nextVisit = nextVisit,
        nextVisitDate = nextVisitDate,
        nextVisitTime = nextVisitTime,
        nextVisitPrepNote = nextVisitPrepNote,
    )
