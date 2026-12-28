package com.itdam.app.feature.questionnaire

import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.model.RecordAnswer
import com.itdam.app.domain.repository.QuestionnaireRepository

/** 테스트 전용, [item]의 첫 화면에서 [건너뛰기]를 누른 것처럼 저장 */
internal suspend fun QuestionnaireRepository.skip(item: QuestionnaireItem) {
    when (item) {
        QuestionnaireItem.DIAGNOSED_DISEASE -> saveDiagnosedDiseases(PresenceAnswer.SKIPPED, emptyList())
        QuestionnaireItem.DRUG_REACTION -> saveDrugReactions(RecordAnswer(PresenceAnswer.SKIPPED, emptyList()))
        QuestionnaireItem.SURGERY_HOSPITALIZATION -> saveSurgeries(RecordAnswer(PresenceAnswer.SKIPPED, emptyList()))
        QuestionnaireItem.CURRENT_MEDICATION -> saveCurrentMedicationAnswer(PresenceAnswer.SKIPPED)
    }
}
