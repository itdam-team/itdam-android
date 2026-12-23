package com.itdam.app.feature.questionnaire

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.domain.model.MedicalDeviceRecord
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.model.RecordAnswer
import com.itdam.app.domain.repository.QuestionnaireRepository
import com.itdam.app.domain.repository.SignupRepository
import com.itdam.app.domain.rule.QuestionnaireStatusLoader

/** 01-10 의료기구, 종류는 꼭 적고 연도와 비고는 비워 둘 수 있는 기록 처리, 저장하면 3번 항목이 작성 완료가 됨 */
internal class MedicalDeviceViewModel(
    private val questionnaireRepository: QuestionnaireRepository,
    private val signupRepository: SignupRepository,
    private val timeProvider: TimeProvider,
    statusLoader: QuestionnaireStatusLoader,
) : RecordAnswerViewModel<MedicalDeviceRecord>(QuestionnaireItem.SURGERY_HOSPITALIZATION, questionnaireRepository, statusLoader) {
    override suspend fun loadAnswer(): ApiResult<RecordAnswer<MedicalDeviceRecord>> = questionnaireRepository.getMedicalDevices()

    override suspend fun saveAnswer(answer: RecordAnswer<MedicalDeviceRecord>): ApiResult<Unit> =
        questionnaireRepository.saveMedicalDevices(answer)

    override suspend fun loadYears(): ApiResult<List<Int>> = signupRepository.loadSelectableYears(timeProvider)

    override fun MedicalDeviceRecord.toDraft(): RecordDraft = RecordDraft(primary = type, secondary = note.orEmpty(), period = period)

    override fun RecordDraft.toRecord(): MedicalDeviceRecord =
        MedicalDeviceRecord(
            type = primary,
            period = period,
            note =
                secondary.ifEmpty {
                    null
                },
        )
}
