package com.itdam.app.feature.questionnaire

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.map
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.rule.QuestionnaireStatusLoader
import com.itdam.app.domain.rule.findLaterUnansweredItem

/**
 * [건너뛰기], [saveSkipped]로 건너뜀을 저장하고 [item]보다 뒤 번호의 미응답 항목을 찾음
 * 성공하면 갈 항목을 담고, 남은 미응답 항목이 없으면 null을 담음
 */
internal suspend fun QuestionnaireStatusLoader.skipAndFindLaterItem(
    item: QuestionnaireItem,
    saveSkipped: suspend () -> ApiResult<*>,
): ApiResult<QuestionnaireItem?> {
    val skipResult = saveSkipped()
    if (skipResult !is ApiResult.Success) return skipResult.map { null }
    return load().map { statuses -> findLaterUnansweredItem(statuses, item) }
}
