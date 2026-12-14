package com.itdam.app.feature.questionnaire

import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.model.QuestionnaireItemStatus
import com.itdam.app.domain.rule.hasUnansweredItem

/** 01-04 문진 체크리스트 화면 상태 */
internal sealed interface QuestionnaireChecklistUiState {
    /** 항목 상태를 불러오는 중 */
    data object Loading : QuestionnaireChecklistUiState

    /** 항목 상태를 불러오지 못함 */
    data object LoadFailed : QuestionnaireChecklistUiState

    /** 항목 상태를 불러옴, 상태가 없는 항목은 미응답으로 봄 */
    data class Loaded(
        val statuses: Map<QuestionnaireItem, QuestionnaireItemStatus>,
    ) : QuestionnaireChecklistUiState {
        /** 미응답 항목이 있는지, 없으면 아래 버튼이 [홈으로] */
        val hasUnanswered: Boolean
            get() = hasUnansweredItem(statuses)

        /** [item]의 상태, 없으면 미응답 */
        fun statusOf(item: QuestionnaireItem): QuestionnaireItemStatus = statuses[item] ?: QuestionnaireItemStatus.UNANSWERED
    }
}
