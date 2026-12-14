package com.itdam.app.feature.questionnaire

import com.itdam.app.domain.model.QuestionnaireItem

/** 01-13 단계 완료 화면 상태 */
internal sealed interface QuestionnaireStepDoneUiState {
    /** 항목 상태를 불러오는 중 */
    data object Loading : QuestionnaireStepDoneUiState

    /** 항목 상태를 불러오지 못함 */
    data object LoadFailed : QuestionnaireStepDoneUiState

    /**
     * 항목 상태를 불러옴
     * [answeredCount]는 건너뛴 항목도 셈, [nextItem]이 없으면 [이어서 작성] 없이 마지막 상태
     */
    data class Loaded(
        val answeredCount: Int,
        val nextItem: QuestionnaireItem?,
    ) : QuestionnaireStepDoneUiState
}
