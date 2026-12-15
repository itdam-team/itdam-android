package com.itdam.app.feature.questionnaire

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.repository.QuestionnaireRepository
import com.itdam.app.domain.rule.countAnsweredItems
import com.itdam.app.domain.rule.findNextUnansweredItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** 01-13 단계 완료, 항목 상태를 불러와 입력 완료 수와 다음 미응답 항목을 정함 */
internal class QuestionnaireStepDoneViewModel(
    private val questionnaireRepository: QuestionnaireRepository,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow<QuestionnaireStepDoneUiState>(QuestionnaireStepDoneUiState.Loading)
    val uiState: StateFlow<QuestionnaireStepDoneUiState> = mutableUiState.asStateFlow()

    /** [finishedItem]을 마친 뒤의 항목 상태 조회, 다음 항목은 뒤 번호의 미응답 항목부터 찾음 */
    fun load(finishedItem: QuestionnaireItem) {
        mutableUiState.value = QuestionnaireStepDoneUiState.Loading
        viewModelScope.launch {
            mutableUiState.value =
                when (val result = questionnaireRepository.getItemStatuses()) {
                    is ApiResult.Success -> {
                        QuestionnaireStepDoneUiState.Loaded(
                            answeredCount = countAnsweredItems(result.data),
                            nextItem = findNextUnansweredItem(result.data, finishedItem),
                        )
                    }

                    else -> {
                        QuestionnaireStepDoneUiState.LoadFailed
                    }
                }
        }
    }
}
