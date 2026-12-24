package com.itdam.app.feature.questionnaire

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.rule.QuestionnaireStatusLoader
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** 01-04 문진 체크리스트, 문진 항목 4개의 상태를 불러옴 */
internal class QuestionnaireChecklistViewModel(
    private val statusLoader: QuestionnaireStatusLoader,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow<QuestionnaireChecklistUiState>(QuestionnaireChecklistUiState.Loading)
    val uiState: StateFlow<QuestionnaireChecklistUiState> = mutableUiState.asStateFlow()

    /**
     * 항목 상태 조회, 화면에 들어올 때마다 불러 항목 화면에서 돌아온 뒤의 상태를 반영
     * [isAfterSignup]이면 지금 먹는 약을 뺌, 가입 뒤에 먹는 약은 04-02에서 고침 (화면정의서 05-01)
     */
    fun load(isAfterSignup: Boolean) {
        val items = if (isAfterSignup) QuestionnaireItem.entries - QuestionnaireItem.CURRENT_MEDICATION else QuestionnaireItem.entries
        // 이미 불러온 상태가 있으면 다시 부르는 동안 목록을 그대로 둠
        if (mutableUiState.value !is QuestionnaireChecklistUiState.Loaded) {
            mutableUiState.value = QuestionnaireChecklistUiState.Loading
        }
        viewModelScope.launch {
            mutableUiState.value =
                when (val result = statusLoader.load()) {
                    is ApiResult.Success -> QuestionnaireChecklistUiState.Loaded(statuses = result.data, items = items)
                    else -> QuestionnaireChecklistUiState.LoadFailed
                }
        }
    }
}
