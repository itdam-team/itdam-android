package com.itdam.app.feature.questionnaire

import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.model.QuestionnaireItemStatus

/** 01-04 문진 체크리스트 화면 상태 */
internal sealed interface QuestionnaireChecklistUiState {
    /** 항목 상태를 불러오는 중 */
    data object Loading : QuestionnaireChecklistUiState

    /** 항목 상태를 불러오지 못함 */
    data object LoadFailed : QuestionnaireChecklistUiState

    /**
     * 항목 상태를 불러옴, 상태가 없는 항목은 미응답으로 봄
     *
     * @param items 보여 줄 항목, 가입 뒤에는 지금 먹는 약을 뺌
     */
    data class Loaded(
        val statuses: Map<QuestionnaireItem, QuestionnaireItemStatus>,
        val items: List<QuestionnaireItem> = QuestionnaireItem.entries,
    ) : QuestionnaireChecklistUiState {
        /** 보여 주는 항목 가운데 미응답이 있는지, 없으면 아래 버튼이 [홈으로] */
        val hasUnanswered: Boolean
            get() = items.any { statusOf(it) == QuestionnaireItemStatus.UNANSWERED }

        /** [item]의 상태, 없으면 미응답 */
        fun statusOf(item: QuestionnaireItem): QuestionnaireItemStatus = statuses[item] ?: QuestionnaireItemStatus.UNANSWERED
    }
}
