package com.itdam.app.feature.visit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.nowLocal
import com.itdam.app.domain.repository.VisitRepository
import com.itdam.app.domain.rule.visitToConfirm
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** 03-03 진료 확인 팝업, 오늘 진료를 불러와 지금 시각과 가장 가까운 진료 하나를 물음 */
internal class VisitConfirmViewModel(
    private val visitRepository: VisitRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow<VisitConfirmUiState>(VisitConfirmUiState.Loading)
    val uiState: StateFlow<VisitConfirmUiState> = mutableUiState.asStateFlow()

    private var loadJob: Job? = null

    /**
     * 05-01의 [현재 진료중이신가요?]를 누를 때마다 오늘 진료를 다시 조회
     * 조회에 실패해도 03-04 진료 선택으로 보내, 거기서 불러오기 실패 안내와 [다시 시도]를 보여 줌
     */
    fun load() {
        reset()
        loadJob =
            viewModelScope.launch {
                val visit =
                    when (val result = visitRepository.getUpcomingVisitCards()) {
                        is ApiResult.Success -> visitToConfirm(result.data, timeProvider.nowLocal())
                        else -> null
                    }
                mutableUiState.value = if (visit == null) VisitConfirmUiState.NothingToAsk else VisitConfirmUiState.Asking(visit)
            }
    }

    /** 팝업을 닫거나 다른 화면으로 갈 때, 다음에 열 때 앞에 물은 진료가 잠깐 보이지 않도록 비움 */
    fun reset() {
        loadJob?.cancel()
        mutableUiState.value = VisitConfirmUiState.Loading
    }
}
