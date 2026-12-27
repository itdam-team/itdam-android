package com.itdam.app.feature.visit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.today
import com.itdam.app.domain.repository.VisitRepository
import com.itdam.app.domain.rule.selectableVisits
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 03-04 진료 선택, 오늘과 다가오는 진료를 불러와 고를 수 있는 진료만 보여 줌 */
internal class VisitSelectViewModel(
    private val visitRepository: VisitRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(VisitSelectUiState(today = timeProvider.today()))
    val uiState: StateFlow<VisitSelectUiState> = mutableUiState.asStateFlow()

    private var loadJob: Job? = null

    /** 진료 조회, 화면에 들어오거나 다른 화면에서 돌아올 때와 [다시 시도] */
    fun load() {
        // 앞의 조회를 멈춰 늦게 온 결과가 새로 불러온 목록을 덮지 않게 함
        loadJob?.cancel()
        mutableUiState.update { it.copy(isLoadFailed = false) }
        loadJob =
            viewModelScope.launch {
                val result = visitRepository.getUpcomingVisitCards()
                val today = timeProvider.today()
                mutableUiState.update {
                    when (result) {
                        is ApiResult.Success -> it.copy(today = today, visits = selectableVisits(result.data, today))

                        // 이미 보여 주던 목록이 있으면 실패해도 그대로 둠
                        else -> it.copy(isLoadFailed = it.visits == null)
                    }
                }
            }
    }
}
