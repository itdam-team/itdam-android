package com.itdam.app.feature.questionnaire

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.model.RecordAnswer
import com.itdam.app.domain.model.SurgeryRecord
import com.itdam.app.domain.repository.QuestionnaireRepository
import com.itdam.app.domain.repository.SignupRepository
import com.itdam.app.domain.rule.QuestionnaireLimits
import com.itdam.app.domain.rule.QuestionnaireStatusLoader
import com.itdam.app.domain.rule.limitedInput

/** 01-08 수술, 수술 이름은 꼭 적고 연도는 비워 둘 수 있는 기록 처리 */
internal class SurgeryViewModel(
    private val questionnaireRepository: QuestionnaireRepository,
    private val signupRepository: SignupRepository,
    private val timeProvider: TimeProvider,
    statusLoader: QuestionnaireStatusLoader,
) : RecordAnswerViewModel<SurgeryRecord>(QuestionnaireItem.SURGERY_HOSPITALIZATION, statusLoader) {
    override suspend fun loadAnswer(): ApiResult<RecordAnswer<SurgeryRecord>> = questionnaireRepository.getSurgeries()

    override suspend fun saveAnswer(answer: RecordAnswer<SurgeryRecord>): ApiResult<RecordAnswer<SurgeryRecord>> =
        questionnaireRepository.saveSurgeries(answer)

    override suspend fun loadYears(): ApiResult<List<Int>> = signupRepository.loadSelectableYears(timeProvider)

    override fun SurgeryRecord.toDraft(): RecordDraft = RecordDraft(primary = name, period = period, id = id)

    override fun RecordDraft.toRecord(): SurgeryRecord = SurgeryRecord(name = primary, period = period, id = id)

    override fun RecordDraft.limited(previous: RecordDraft): RecordDraft =
        copy(primary = limitedInput(previous.primary, primary, QuestionnaireLimits.SURGERY_NAME_MAX_LENGTH))
}
