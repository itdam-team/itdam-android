package com.itdam.app.feature.questionnaire

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.rule.QuestionnaireStatusLoader
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 01-04 문진 체크리스트, 문진 항목 4개의 상태를 불러옴 */
internal class QuestionnaireChecklistViewModel(
    private val statusLoader: QuestionnaireStatusLoader,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow<QuestionnaireChecklistUiState>(QuestionnaireChecklistUiState.Loading)
    val uiState: StateFlow<QuestionnaireChecklistUiState> = mutableUiState.asStateFlow()

    private var loadJob: Job? = null

    /**
     * 항목 상태 조회, 화면에 들어올 때마다 불러 항목 화면에서 돌아온 뒤의 상태를 반영
     * 앞서 불러온 목록이 있으면 조회하는 동안과 실패했을 때도 그대로 보여 주고, 처음 조회에 실패했을 때만 다시 시도 표시
     * [isAfterSignup]이면 지금 먹는 약을 뺌, 가입 뒤에 먹는 약은 04-02에서 고침 (화면정의서 05-01)
     */
    fun load(isAfterSignup: Boolean) {
        val items = if (isAfterSignup) QuestionnaireItem.entries - QuestionnaireItem.CURRENT_MEDICATION else QuestionnaireItem.entries
        // 앞의 조회를 멈춰 늦게 온 결과가 새로 불러온 상태를 덮지 않게 함
        loadJob?.cancel()
        if (mutableUiState.value !is QuestionnaireChecklistUiState.Loaded) {
            mutableUiState.value = QuestionnaireChecklistUiState.Loading
        }
        loadJob =
            viewModelScope.launch {
                val result = statusLoader.load()
                mutableUiState.update { current ->
                    when {
                        result is ApiResult.Success -> QuestionnaireChecklistUiState.Loaded(statuses = result.data, items = items)
                        current is QuestionnaireChecklistUiState.Loaded -> current
                        else -> QuestionnaireChecklistUiState.LoadFailed
                    }
                }
            }
    }
}
