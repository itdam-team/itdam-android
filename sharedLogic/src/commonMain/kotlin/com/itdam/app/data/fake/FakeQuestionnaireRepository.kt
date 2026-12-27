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
    private val statuses =
        QuestionnaireItem.entries.associateWith { QuestionnaireItemStatus.UNANSWERED }.toMutableMap()
    private var diagnosedDiseases = RecordAnswer.unanswered<DiseaseRecord>()
    private var drugReactions = RecordAnswer.unanswered<DrugReactionRecord>()
    private var surgeries = RecordAnswer.unanswered<SurgeryRecord>()
    private var hospitalizations = RecordAnswer.unanswered<HospitalizationRecord>()
    private var medicalDevices = RecordAnswer.unanswered<MedicalDeviceRecord>()
    private var nextRecordId = 1

    override suspend fun getItemStatuses(): ApiResult<Map<QuestionnaireItem, QuestionnaireItemStatus>> =
        ApiResult.Success(statuses + (QuestionnaireItem.CURRENT_MEDICATION to medicationStore.currentMedicationAnswer.toStatus()))

    override suspend fun skipItem(item: QuestionnaireItem): ApiResult<Unit> {
        statuses[item] = QuestionnaireItemStatus.SKIPPED
        when (item) {
            QuestionnaireItem.DIAGNOSED_DISEASE -> {
                diagnosedDiseases = skipped()
            }

            QuestionnaireItem.DRUG_REACTION -> {
                drugReactions = skipped()
            }

            QuestionnaireItem.SURGERY_HOSPITALIZATION -> {
                surgeries = skipped()
                hospitalizations = skipped()
                medicalDevices = skipped()
            }

            QuestionnaireItem.CURRENT_MEDICATION -> {
                medicationStore.currentMedicationAnswer = PresenceAnswer.SKIPPED
            }
        }
        return ApiResult.Success(Unit)
    }

    override suspend fun getDiagnosedDiseases(): ApiResult<RecordAnswer<DiseaseRecord>> = ApiResult.Success(diagnosedDiseases)

    override suspend fun saveDiagnosedDiseases(
        presence: PresenceAnswer,
        diseaseNames: List<String>,
    ): ApiResult<Unit> {
        val savedRecords = diagnosedDiseases.records.associateBy { it.diseaseName }
        val records =
            if (presence == PresenceAnswer.YES) {
                diseaseNames.map { name -> savedRecords[name] ?: DiseaseRecord(diseaseName = name, id = newRecordId()) }
            } else {
                emptyList()
            }
        diagnosedDiseases = RecordAnswer(presence, records)
        // [있어요]는 01-06 병별 기록까지 저장해야 작성 완료
        if (presence != PresenceAnswer.YES) {
            statuses[QuestionnaireItem.DIAGNOSED_DISEASE] = QuestionnaireItemStatus.COMPLETED
        }
        return ApiResult.Success(Unit)
    }

    override suspend fun saveDiseaseRecords(records: List<DiseaseRecord>): ApiResult<Unit> {
        diagnosedDiseases = diagnosedDiseases.copy(records = records)
        statuses[QuestionnaireItem.DIAGNOSED_DISEASE] = QuestionnaireItemStatus.COMPLETED
        return ApiResult.Success(Unit)
    }

    override suspend fun getDrugReactions(): ApiResult<RecordAnswer<DrugReactionRecord>> = ApiResult.Success(drugReactions)

    override suspend fun saveDrugReactions(answer: RecordAnswer<DrugReactionRecord>): ApiResult<RecordAnswer<DrugReactionRecord>> {
        drugReactions = answer.mapRecords { it.copy(id = it.id ?: newRecordId()) }
        statuses[QuestionnaireItem.DRUG_REACTION] = QuestionnaireItemStatus.COMPLETED
        return ApiResult.Success(drugReactions)
    }

    override suspend fun getSurgeries(): ApiResult<RecordAnswer<SurgeryRecord>> = ApiResult.Success(surgeries)

    override suspend fun saveSurgeries(answer: RecordAnswer<SurgeryRecord>): ApiResult<RecordAnswer<SurgeryRecord>> {
        surgeries = answer.mapRecords { it.copy(id = it.id ?: newRecordId()) }
        return ApiResult.Success(surgeries)
    }

    override suspend fun getHospitalizations(): ApiResult<RecordAnswer<HospitalizationRecord>> = ApiResult.Success(hospitalizations)

    override suspend fun saveHospitalizations(answer: RecordAnswer<HospitalizationRecord>): ApiResult<RecordAnswer<HospitalizationRecord>> {
        hospitalizations = answer.mapRecords { it.copy(id = it.id ?: newRecordId()) }
        return ApiResult.Success(hospitalizations)
    }

    override suspend fun getMedicalDevices(): ApiResult<RecordAnswer<MedicalDeviceRecord>> = ApiResult.Success(medicalDevices)

    override suspend fun saveMedicalDevices(answer: RecordAnswer<MedicalDeviceRecord>): ApiResult<RecordAnswer<MedicalDeviceRecord>> {
        medicalDevices = answer.mapRecords { it.copy(id = it.id ?: newRecordId()) }
        statuses[QuestionnaireItem.SURGERY_HOSPITALIZATION] = QuestionnaireItemStatus.COMPLETED
        return ApiResult.Success(medicalDevices)
    }

    override suspend fun getCurrentMedicationAnswer(): ApiResult<PresenceAnswer> =
        ApiResult.Success(medicationStore.currentMedicationAnswer)

    override suspend fun saveCurrentMedicationAnswer(presence: PresenceAnswer): ApiResult<Unit> {
        medicationStore.currentMedicationAnswer = presence
        return ApiResult.Success(Unit)
    }

    override fun reset() {
        QuestionnaireItem.entries.forEach { statuses[it] = QuestionnaireItemStatus.UNANSWERED }
        diagnosedDiseases = RecordAnswer.unanswered()
        drugReactions = RecordAnswer.unanswered()
        surgeries = RecordAnswer.unanswered()
        hospitalizations = RecordAnswer.unanswered()
        medicalDevices = RecordAnswer.unanswered()
    }

    /** 지금 먹는 약은 답 하나로 끝나는 항목이라 답이 곧 상태 */
    private fun PresenceAnswer.toStatus(): QuestionnaireItemStatus =
        when (this) {
            PresenceAnswer.UNANSWERED -> QuestionnaireItemStatus.UNANSWERED
            PresenceAnswer.SKIPPED -> QuestionnaireItemStatus.SKIPPED
            PresenceAnswer.YES, PresenceAnswer.NO -> QuestionnaireItemStatus.COMPLETED
        }

    private fun newRecordId(): String = "${nextRecordId++}"

    private fun <T> RecordAnswer<T>.mapRecords(transform: (T) -> T): RecordAnswer<T> = copy(records = records.map(transform))

    private fun <T> skipped(): RecordAnswer<T> = RecordAnswer(PresenceAnswer.SKIPPED, emptyList())
}
