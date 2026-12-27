package com.itdam.app.feature.questionnaire

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.domain.model.HospitalizationRecord
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.model.RecordAnswer
import com.itdam.app.domain.repository.QuestionnaireRepository
import com.itdam.app.domain.repository.SignupRepository
import com.itdam.app.domain.rule.QuestionnaireLimits
import com.itdam.app.domain.rule.QuestionnaireStatusLoader
import com.itdam.app.domain.rule.limitedInput

/** 01-09 입원, 입원 이유는 꼭 적고 연도와 병원은 비워 둘 수 있는 기록 처리 */
internal class HospitalizationViewModel(
    private val questionnaireRepository: QuestionnaireRepository,
    private val signupRepository: SignupRepository,
    private val timeProvider: TimeProvider,
    statusLoader: QuestionnaireStatusLoader,
) : RecordAnswerViewModel<HospitalizationRecord>(QuestionnaireItem.SURGERY_HOSPITALIZATION, statusLoader) {
    override suspend fun loadAnswer(): ApiResult<RecordAnswer<HospitalizationRecord>> = questionnaireRepository.getHospitalizations()

    override suspend fun saveAnswer(answer: RecordAnswer<HospitalizationRecord>): ApiResult<RecordAnswer<HospitalizationRecord>> =
        questionnaireRepository.saveHospitalizations(answer)

    override suspend fun loadYears(): ApiResult<List<Int>> = signupRepository.loadSelectableYears(timeProvider)

    override fun HospitalizationRecord.toDraft(): RecordDraft =
        RecordDraft(primary = reason, secondary = hospitalName.orEmpty(), period = period, id = id)

    override fun RecordDraft.toRecord(): HospitalizationRecord =
        HospitalizationRecord(reason = primary, period = period, hospitalName = secondary.ifEmpty { null }, id = id)

    override fun RecordDraft.limited(previous: RecordDraft): RecordDraft =
        copy(
            primary = limitedInput(previous.primary, primary, QuestionnaireLimits.HOSPITALIZATION_REASON_MAX_LENGTH),
            secondary = limitedInput(previous.secondary, secondary, QuestionnaireLimits.HOSPITAL_NAME_MAX_LENGTH),
        )
}
