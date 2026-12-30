package com.itdam.app.feature.visit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.repository.VisitRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 03-02 새 일정 저장 뒤의 등록 완료 화면, 방금 저장한 일정을 불러와 병원과 방문일을 보여 줌 */
internal class VisitScheduleDoneViewModel(
    private val visitId: String,
    private val visitRepository: VisitRepository,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(VisitScheduleDoneUiState())
    val uiState: StateFlow<VisitScheduleDoneUiState> = mutableUiState.asStateFlow()

    init {
        load()
    }

    /** 저장한 일정 조회, 불러오기 실패 뒤 [다시 시도]도 이 함수 */
    fun load() {
        mutableUiState.update { it.copy(isLoading = true, isLoadFailed = false) }
        viewModelScope.launch {
            when (val result = visitRepository.getVisitSchedule(visitId)) {
                is ApiResult.Success -> mutableUiState.update { it.copy(schedule = result.data, isLoading = false) }
                else -> mutableUiState.update { it.copy(isLoading = false, isLoadFailed = true) }
            }
        }
    }
}
