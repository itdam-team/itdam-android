package com.itdam.app.data.fake

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.DiseaseRecord
import com.itdam.app.domain.model.DrugReactionRecord
import com.itdam.app.domain.model.HospitalizationRecord
import com.itdam.app.domain.model.MedicalDeviceRecord
import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.model.QuestionnaireItemStatus
import com.itdam.app.domain.model.RecordAnswer
import com.itdam.app.domain.model.SurgeryRecord
import com.itdam.app.domain.repository.QuestionnaireRepository

/**
 * 가짜 문진 저장소, 답을 메모리에 들고 있고 앱을 다시 열면 모두 미응답으로 돌아감
 * 지금 먹는 약 답은 약 등록으로도 바뀌어 [FakeMedicationStore]에 둠
 * 임시 - 문진 API 명세 확정되면 실제 저장소로 교체
 */
public class FakeQuestionnaireRepository(
    private val medicationStore: FakeMedicationStore,
) : QuestionnaireRepository,
    ResettableFakeData {
    private var diagnosedDiseases = RecordAnswer.unanswered<DiseaseRecord>()
    private var drugReactions = RecordAnswer.unanswered<DrugReactionRecord>()
    private var surgeries = RecordAnswer.unanswered<SurgeryRecord>()
    private var hospitalizations = RecordAnswer.unanswered<HospitalizationRecord>()
    private var medicalDevices = RecordAnswer.unanswered<MedicalDeviceRecord>()
    private var nextRecordId = 1

    override suspend fun getItemStatuses(): ApiResult<Map<QuestionnaireItem, QuestionnaireItemStatus>> =
        ApiResult.Success(
            mapOf(
                QuestionnaireItem.DIAGNOSED_DISEASE to statusOf(diagnosedDiseases.presence),
                QuestionnaireItem.DRUG_REACTION to statusOf(drugReactions.presence),
                QuestionnaireItem.SURGERY_HOSPITALIZATION to
                    statusOf(surgeries.presence, hospitalizations.presence, medicalDevices.presence),
                QuestionnaireItem.CURRENT_MEDICATION to statusOf(medicationStore.currentMedicationAnswer),
            ),
        )

    override suspend fun getDiseaseNames(): ApiResult<List<String>> = ApiResult.Success(DISEASE_NAMES)

    override suspend fun getDiagnosedDiseases(): ApiResult<RecordAnswer<DiseaseRecord>> = ApiResult.Success(diagnosedDiseases)

    override suspend fun saveDiagnosedDiseases(
        presence: PresenceAnswer,
        diseaseNames: List<String>,
    ): ApiResult<Unit> {
        val savedRecords = diagnosedDiseases.records.associateBy { it.diseaseName }
        val records = diseaseNames.map { name -> savedRecords[name] ?: DiseaseRecord(diseaseName = name, id = newRecordId()) }
        diagnosedDiseases = diagnosedDiseases.replacedWith(RecordAnswer(presence, records))
        return ApiResult.Success(Unit)
    }

    override suspend fun saveDiseaseRecords(records: List<DiseaseRecord>): ApiResult<Unit> {
        diagnosedDiseases = RecordAnswer(PresenceAnswer.YES, records)
        return ApiResult.Success(Unit)
    }

    override suspend fun getDrugReactions(): ApiResult<RecordAnswer<DrugReactionRecord>> = ApiResult.Success(drugReactions)

    override suspend fun saveDrugReactions(answer: RecordAnswer<DrugReactionRecord>): ApiResult<RecordAnswer<DrugReactionRecord>> {
        drugReactions = drugReactions.replacedWith(answer.mapRecords { it.copy(id = it.id ?: newRecordId()) })
        return ApiResult.Success(drugReactions)
    }

    override suspend fun getSurgeries(): ApiResult<RecordAnswer<SurgeryRecord>> = ApiResult.Success(surgeries)

    override suspend fun saveSurgeries(answer: RecordAnswer<SurgeryRecord>): ApiResult<RecordAnswer<SurgeryRecord>> {
        surgeries = surgeries.replacedWith(answer.mapRecords { it.copy(id = it.id ?: newRecordId()) })
        if (answer.presence == PresenceAnswer.SKIPPED) {
            hospitalizations = hospitalizations.skippedIfUnanswered()
            medicalDevices = medicalDevices.skippedIfUnanswered()
        }
        return ApiResult.Success(surgeries)
    }

    override suspend fun getHospitalizations(): ApiResult<RecordAnswer<HospitalizationRecord>> = ApiResult.Success(hospitalizations)

    override suspend fun saveHospitalizations(answer: RecordAnswer<HospitalizationRecord>): ApiResult<RecordAnswer<HospitalizationRecord>> {
        hospitalizations = hospitalizations.replacedWith(answer.mapRecords { it.copy(id = it.id ?: newRecordId()) })
        if (answer.presence == PresenceAnswer.SKIPPED) medicalDevices = medicalDevices.skippedIfUnanswered()
        return ApiResult.Success(hospitalizations)
    }

    override suspend fun getMedicalDevices(): ApiResult<RecordAnswer<MedicalDeviceRecord>> = ApiResult.Success(medicalDevices)

    override suspend fun saveMedicalDevices(answer: RecordAnswer<MedicalDeviceRecord>): ApiResult<RecordAnswer<MedicalDeviceRecord>> {
        medicalDevices = medicalDevices.replacedWith(answer.mapRecords { it.copy(id = it.id ?: newRecordId()) })
        return ApiResult.Success(medicalDevices)
    }

    override suspend fun getCurrentMedicationAnswer(): ApiResult<PresenceAnswer> =
        ApiResult.Success(medicationStore.currentMedicationAnswer)

    override suspend fun saveCurrentMedicationAnswer(presence: PresenceAnswer): ApiResult<Unit> {
        val keepsYes = presence == PresenceAnswer.SKIPPED && medicationStore.currentMedicationAnswer == PresenceAnswer.YES
        if (!keepsYes) medicationStore.currentMedicationAnswer = presence
        return ApiResult.Success(Unit)
    }

    override suspend fun clearCurrentMedications(): ApiResult<Unit> {
        medicationStore.clearBundles()
        return ApiResult.Success(Unit)
    }

    override fun reset() {
        diagnosedDiseases = RecordAnswer.unanswered()
        drugReactions = RecordAnswer.unanswered()
        surgeries = RecordAnswer.unanswered()
        hospitalizations = RecordAnswer.unanswered()
        medicalDevices = RecordAnswer.unanswered()
    }

    /** 항목에 든 질문의 답으로 정한 상태, 하나라도 답하지 않았으면 미응답이고 모두 건너뛰었을 때만 건너뜀 */
    private fun statusOf(vararg answers: PresenceAnswer): QuestionnaireItemStatus =
        when {
            answers.any { it == PresenceAnswer.UNANSWERED } -> QuestionnaireItemStatus.UNANSWERED
            answers.all { it == PresenceAnswer.SKIPPED } -> QuestionnaireItemStatus.SKIPPED
            else -> QuestionnaireItemStatus.COMPLETED
        }

    /** 새 답으로 바꿈, [있어요]가 아니면 기록을 비우고 이미 [있어요]인 답은 건너뛰어도 그대로 둠 */
    private fun <T> RecordAnswer<T>.replacedWith(answer: RecordAnswer<T>): RecordAnswer<T> =
        when {
            answer.presence == PresenceAnswer.YES -> answer
            answer.presence == PresenceAnswer.SKIPPED && presence == PresenceAnswer.YES -> this
            else -> RecordAnswer(answer.presence, emptyList())
        }

    private fun <T> RecordAnswer<T>.skippedIfUnanswered(): RecordAnswer<T> =
        if (presence == PresenceAnswer.UNANSWERED) RecordAnswer(PresenceAnswer.SKIPPED, emptyList()) else this

    private fun newRecordId(): String = "${nextRecordId++}"

    private fun <T> RecordAnswer<T>.mapRecords(transform: (T) -> T): RecordAnswer<T> = copy(records = records.map(transform))

    private companion object {
        val DISEASE_NAMES =
            listOf("고혈압", "당뇨병", "이상지질혈증", "심부전", "심근경색", "부정맥", "천식", "COPD", "폐렴", "신부전", "뇌졸중")
    }
}
