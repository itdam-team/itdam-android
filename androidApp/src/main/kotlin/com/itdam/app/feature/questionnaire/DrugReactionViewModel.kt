package com.itdam.app.feature.questionnaire

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.DrugReactionRecord
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.model.RecordAnswer
import com.itdam.app.domain.repository.QuestionnaireRepository
import com.itdam.app.domain.rule.QuestionnaireLimits
import com.itdam.app.domain.rule.QuestionnaireStatusLoader
import com.itdam.app.domain.rule.limitedInput

/** 01-07 약 반응, 증상은 꼭 적고 약 이름은 비워 둘 수 있는 기록 처리 */
internal class DrugReactionViewModel(
    private val questionnaireRepository: QuestionnaireRepository,
    statusLoader: QuestionnaireStatusLoader,
) : RecordAnswerViewModel<DrugReactionRecord>(QuestionnaireItem.DRUG_REACTION, statusLoader) {
    override suspend fun loadAnswer(): ApiResult<RecordAnswer<DrugReactionRecord>> = questionnaireRepository.getDrugReactions()

    override suspend fun saveAnswer(answer: RecordAnswer<DrugReactionRecord>): ApiResult<RecordAnswer<DrugReactionRecord>> =
        questionnaireRepository.saveDrugReactions(answer)

    override fun DrugReactionRecord.toDraft(): RecordDraft = RecordDraft(primary = symptom, secondary = drugName.orEmpty(), id = id)

    override fun RecordDraft.toRecord(): DrugReactionRecord =
        DrugReactionRecord(drugName = secondary.ifEmpty { null }, symptom = primary, id = id)

    override fun RecordDraft.limited(previous: RecordDraft): RecordDraft =
        copy(
            primary = limitedInput(previous.primary, primary, QuestionnaireLimits.SYMPTOM_MAX_LENGTH),
            secondary = limitedInput(previous.secondary, secondary, QuestionnaireLimits.DRUG_NAME_MAX_LENGTH),
        )
}
