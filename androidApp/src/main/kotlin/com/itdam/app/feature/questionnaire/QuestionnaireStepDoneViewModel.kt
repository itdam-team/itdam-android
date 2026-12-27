package com.itdam.app.feature.questionnaire

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.rule.QuestionnaireStatusLoader
import com.itdam.app.domain.rule.findNextUnansweredItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 01-13 단계 완료, 항목 상태를 불러와 다음 미응답 항목을 정함 */
internal class QuestionnaireStepDoneViewModel(
    private val statusLoader: QuestionnaireStatusLoader,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow<QuestionnaireStepDoneUiState>(QuestionnaireStepDoneUiState.Loading)
    val uiState: StateFlow<QuestionnaireStepDoneUiState> = mutableUiState.asStateFlow()

    private var loadJob: Job? = null

    /**
     * [finishedItem]을 마친 뒤의 항목 상태 조회, 다음 항목은 뒤 번호의 미응답 항목부터 찾음
     * 화면을 돌려 다시 그려질 때도 부르므로 앞서 불러온 내용이 있으면 조회하는 동안과 실패했을 때도 그대로 보여 줌
     */
    fun load(finishedItem: QuestionnaireItem) {
        // 앞의 조회를 멈춰 늦게 온 결과가 새로 불러온 상태를 덮지 않게 함
        loadJob?.cancel()
        if (mutableUiState.value !is QuestionnaireStepDoneUiState.Loaded) {
            mutableUiState.value = QuestionnaireStepDoneUiState.Loading
        }
        loadJob =
            viewModelScope.launch {
                val result = statusLoader.load()
                mutableUiState.update { current ->
                    when {
                        result is ApiResult.Success -> {
                            QuestionnaireStepDoneUiState.Loaded(nextItem = findNextUnansweredItem(result.data, finishedItem))
                        }

                        current is QuestionnaireStepDoneUiState.Loaded -> {
                            current
                        }

                        else -> {
                            QuestionnaireStepDoneUiState.LoadFailed
                        }
                    }
                }
            }
    }
}
