package com.itdam.app.feature.visit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.repository.VisitRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 03-05 커닝페이퍼, 진료 하나의 일정과 질문 · 메모 · 수치를 불러옴
 * 진료 중 상태로 열면 진료 시작을 기록
 */
internal class CheatSheetViewModel(
    private val visitId: String,
    isWritingAhead: Boolean,
    private val visitRepository: VisitRepository,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(CheatSheetUiState(isWritingAhead = isWritingAhead))
    val uiState: StateFlow<CheatSheetUiState> = mutableUiState.asStateFlow()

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
                    it.copy(
                        hospitalText = scheduleResult.data.hospitalText,
                        disease = scheduleResult.data.disease,
                        memo = memoResult.data,
                        isLoading = false,
                    )
                }
            } else {
                mutableUiState.update { it.copy(isLoading = false, isLoadFailed = true) }
            }
        }
    }
}
