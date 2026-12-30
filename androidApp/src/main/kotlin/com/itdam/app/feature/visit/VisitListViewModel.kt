package com.itdam.app.feature.visit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.today
import com.itdam.app.domain.repository.VisitRepository
import com.itdam.app.domain.rule.VisitListTab
import com.itdam.app.domain.rule.VisitPeriod
import kotlinx.coroutines.Job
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

    private var loadJob: Job? = null

    /**
     * 진료 목록 조회, 화면에 들어오거나 다른 화면에서 돌아올 때와 [다시 시도]
     * 앞서 불러온 목록이 있으면 비어 있더라도 조회하는 동안과 실패했을 때 그대로 보여 줌
     */
    fun load() {
        // 앞의 조회를 멈춰 늦게 온 결과가 새로 불러온 목록을 덮지 않게 함
        loadJob?.cancel()
        mutableUiState.update { it.copy(today = timeProvider.today(), isLoading = it.cards == null, isLoadFailed = false) }
        loadJob =
            viewModelScope.launch {
                val result = visitRepository.getAllVisitCards()
                mutableUiState.update {
                    when (result) {
                        is ApiResult.Success -> it.copy(cards = result.data, isLoading = false)
                        else -> it.copy(isLoading = false, isLoadFailed = it.cards == null)
                    }
                }
            }
    }

    /** 기간 칩을 눌러 기간 선택 시트를 엶 */
    fun openPeriodSheet() {
        mutableUiState.update { it.copy(isPeriodSheetOpen = true) }
    }

    /** [닫기]나 바깥을 눌러 시트를 닫음, 기간은 그대로 */
    fun closePeriodSheet() {
        mutableUiState.update { it.copy(isPeriodSheetOpen = false) }
    }

    /** 시트에서 기간을 누르면 바로 목록에 적용하고 시트를 닫음 */
    fun selectPeriod(period: VisitPeriod) {
        mutableUiState.update { it.copy(period = period, isPeriodSheetOpen = false) }
    }

    /** 탭 칩, [전체] [예약] [지난 진료] 가운데 하나 */
    fun selectTab(tab: VisitListTab) {
        mutableUiState.update { it.copy(tab = tab) }
    }
}
