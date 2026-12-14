package com.itdam.app.feature.questionnaire

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.repository.QuestionnaireRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** 01-04 문진 체크리스트, 문진 항목 4개의 상태를 불러옴 */
internal class QuestionnaireChecklistViewModel(
    private val questionnaireRepository: QuestionnaireRepository,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow<QuestionnaireChecklistUiState>(QuestionnaireChecklistUiState.Loading)
    val uiState: StateFlow<QuestionnaireChecklistUiState> = mutableUiState.asStateFlow()

    /** 항목 상태 조회, 화면에 들어올 때마다 불러 항목 화면에서 돌아온 뒤의 상태를 반영 */
    fun load() {
        // 이미 불러온 상태가 있으면 다시 부르는 동안 목록을 그대로 둠
        if (mutableUiState.value !is QuestionnaireChecklistUiState.Loaded) {
            mutableUiState.value = QuestionnaireChecklistUiState.Loading
        }
        viewModelScope.launch {
            mutableUiState.value =
                when (val result = questionnaireRepository.getItemStatuses()) {
                    is ApiResult.Success -> QuestionnaireChecklistUiState.Loaded(result.data)
                    else -> QuestionnaireChecklistUiState.LoadFailed
                }
        }
    }
}
