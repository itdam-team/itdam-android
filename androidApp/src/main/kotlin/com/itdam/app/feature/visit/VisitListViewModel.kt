package com.itdam.app.feature.visit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.today
import com.itdam.app.domain.repository.VisitRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 03-01 진료 전체보기, 다가오는 진료와 지난 진료를 불러와 기간 · 탭으로 거름 */
internal class VisitListViewModel(
    private val visitRepository: VisitRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(VisitListUiState(today = timeProvider.today()))
    val uiState: StateFlow<VisitListUiState> = mutableUiState.asStateFlow()

    /** 진료 목록 조회, 화면에 들어오거나 다른 화면에서 돌아올 때와 [다시 시도] */
    fun load() {
        val hasCards = mutableUiState.value.cards.isNotEmpty()
        // 이미 보여 주던 목록이 있으면 자리 표시로 바꾸지 않고 새 목록이 오면 바꿈
        mutableUiState.update { it.copy(today = timeProvider.today(), isLoading = !hasCards, isLoadFailed = false) }
        viewModelScope.launch {
            when (val result = visitRepository.getAllVisitCards()) {
                is ApiResult.Success -> mutableUiState.update { it.copy(cards = result.data, isLoading = false) }
                else -> mutableUiState.update { it.copy(isLoading = false, isLoadFailed = !hasCards) }
            }
        }
    }
}
