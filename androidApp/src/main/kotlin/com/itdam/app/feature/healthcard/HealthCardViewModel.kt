package com.itdam.app.feature.healthcard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.HealthCardSharingItem
import com.itdam.app.domain.repository.HealthCardRepository
import com.itdam.app.domain.repository.HealthCardSharingRepository
import com.itdam.app.domain.rule.QuestionnaireStatusLoader
import com.itdam.app.domain.rule.countAnsweredItems
import com.itdam.app.domain.rule.findFirstUnansweredItem
import com.itdam.app.feature.questionnaire.LoadState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 05-01 건강 카드, 시트를 펼칠 때마다 카드 내용과 공개 항목, 문진 항목 상태를 다시 조회 */
internal class HealthCardViewModel(
    private val healthCardRepository: HealthCardRepository,
    private val sharingRepository: HealthCardSharingRepository,
    private val statusLoader: QuestionnaireStatusLoader,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(HealthCardUiState())
    val uiState: StateFlow<HealthCardUiState> = mutableUiState.asStateFlow()

    private var loadJob: Job? = null

    /**
     * 시트를 펼칠 때와 [다시 시도], 펼친 구역은 접고 새로 조회
     * 앞서 불러온 내용이 있으면 조회하는 동안과 실패했을 때도 그대로 보여 줌
     */
    fun load() {
        loadJob?.cancel()
        mutableUiState.update {
            it.copy(loadState = if (it.card == null) LoadState.Loading else LoadState.Loaded, expandedItems = emptySet())
        }
        loadJob =
            viewModelScope.launch {
                val card = healthCardRepository.getHealthCard()
                val settings = sharingRepository.getSharingSettings()
                val statuses = statusLoader.load()
                mutableUiState.update {
                    when {
                        card is ApiResult.Success && settings is ApiResult.Success && statuses is ApiResult.Success -> {
                            it.copy(
                                loadState = LoadState.Loaded,
                                card = card.data,
                                visibleItems = settings.data.visibleItems,
                                answeredCount = countAnsweredItems(statuses.data),
                                firstUnansweredItem = findFirstUnansweredItem(statuses.data),
                            )
                        }

                        it.card == null -> {
                            it.copy(loadState = LoadState.LoadFailed)
                        }

                        else -> {
                            it
                        }
                    }
                }
            }
    }

    /** "...더 보기" · "접기", 그 구역만 펼치거나 접음 */
    fun toggleExpanded(item: HealthCardSharingItem) {
        mutableUiState.update {
            it.copy(expandedItems = if (item in it.expandedItems) it.expandedItems - item else it.expandedItems + item)
        }
    }
}
