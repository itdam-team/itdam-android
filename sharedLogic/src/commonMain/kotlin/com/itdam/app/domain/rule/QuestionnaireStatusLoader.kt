package com.itdam.app.domain.rule

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.map
import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.model.QuestionnaireItemStatus
import com.itdam.app.domain.repository.MedicationBundleRepository
import com.itdam.app.domain.repository.QuestionnaireRepository

/**
 * 화면에 보여 줄 문진 항목 상태 조회, 01-04 · 01-13과 [건너뛰기] 뒤에 갈 항목을 찾을 때 사용
 * 저장된 상태에는 약 목록이 없어, 지금 먹는 약이 작성 완료면 답과 약 묶음을 더 조회해 [currentMedicationAnswer]로 맞춤
 */
public class QuestionnaireStatusLoader(
    private val questionnaireRepository: QuestionnaireRepository,
    private val medicationBundleRepository: MedicationBundleRepository,
) {
    /** 항목 네 개의 상태, 조회가 하나라도 실패하면 그 실패를 돌려줌 */
    public suspend fun load(): ApiResult<Map<QuestionnaireItem, QuestionnaireItemStatus>> {
        val result = questionnaireRepository.getItemStatuses()
        if (result !is ApiResult.Success) return result
        val statuses = result.data
        if (statuses[QuestionnaireItem.CURRENT_MEDICATION] != QuestionnaireItemStatus.COMPLETED) return result

        val answer = questionnaireRepository.getCurrentMedicationAnswer()
        if (answer !is ApiResult.Success) return answer.map { statuses }

        return medicationBundleRepository.getBundles().map { bundles ->
            if (currentMedicationAnswer(answer.data, bundles) == PresenceAnswer.UNANSWERED) {
                statuses + (QuestionnaireItem.CURRENT_MEDICATION to QuestionnaireItemStatus.UNANSWERED)
            } else {
                statuses
            }
        }
    }
}
