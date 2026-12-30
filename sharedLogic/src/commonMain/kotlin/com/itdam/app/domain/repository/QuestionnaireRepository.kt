package com.itdam.app.domain.repository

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

/**
 * 문진 항목 네 개의 상태와 항목별 답 저장 · 조회
 * [건너뛰기]는 답을 [PresenceAnswer.SKIPPED]로 저장, 이미 [있어요]로 저장한 답과 기록은 건너뛰어도 그대로 유지
 */
public interface QuestionnaireRepository {
    /** 01-04 · 01-13에 들어올 때 문진 항목 네 개의 상태 조회 */
    public suspend fun getItemStatuses(): ApiResult<Map<QuestionnaireItem, QuestionnaireItemStatus>>

    /** 01-05에 들어올 때 고를 수 있는 병명 목록 조회, 칩으로 보여 줄 순서 */
    public suspend fun getDiseaseNames(): ApiResult<List<String>>

    /** 01-05 · 01-06에 들어올 때 진단받은 병과 병별 기록 조회 */
    public suspend fun getDiagnosedDiseases(): ApiResult<RecordAnswer<DiseaseRecord>>

    /**
     * 01-05 [다음으로] · [건너뛰기]를 누를 때 있나요 답과 고른 병 저장, 다시 고른 병의 병별 기록은 유지
     * [있어요]도 저장하는 순간 항목 작성 완료, 01-06 병별 기록은 비워 둘 수 있음
     */
    public suspend fun saveDiagnosedDiseases(
        presence: PresenceAnswer,
        diseaseNames: List<String>,
    ): ApiResult<Unit>

    /** 01-06 [작성 내용 저장]을 누를 때 병별 기록 저장 */
    public suspend fun saveDiseaseRecords(records: List<DiseaseRecord>): ApiResult<Unit>

    /** 01-07에 들어올 때 약 반응 답 조회 */
    public suspend fun getDrugReactions(): ApiResult<RecordAnswer<DrugReactionRecord>>

    /** 01-07 [다음으로] · [건너뛰기]를 누를 때 약 반응 답 저장, 새 기록에 id를 붙여 돌려줌 */
    public suspend fun saveDrugReactions(answer: RecordAnswer<DrugReactionRecord>): ApiResult<RecordAnswer<DrugReactionRecord>>

    /** 01-08에 들어올 때 수술 답 조회 */
    public suspend fun getSurgeries(): ApiResult<RecordAnswer<SurgeryRecord>>

    /**
     * 01-08 [다음으로] · [건너뛰기]를 누를 때 수술 답 저장, 새 기록에 id를 붙여 돌려줌
     * 3번 항목은 01-10까지 답해야 작성 완료, 건너뛰면 아직 답하지 않은 입원과 의료기구도 건너뜀으로 저장
     */
    public suspend fun saveSurgeries(answer: RecordAnswer<SurgeryRecord>): ApiResult<RecordAnswer<SurgeryRecord>>

    /** 01-09에 들어올 때 입원 답 조회 */
    public suspend fun getHospitalizations(): ApiResult<RecordAnswer<HospitalizationRecord>>

    /**
     * 01-09 [다음으로] · [건너뛰기]를 누를 때 입원 답 저장, 새 기록에 id를 붙여 돌려줌
     * 건너뛰면 아직 답하지 않은 의료기구도 건너뜀으로 저장
     */
    public suspend fun saveHospitalizations(answer: RecordAnswer<HospitalizationRecord>): ApiResult<RecordAnswer<HospitalizationRecord>>

    /** 01-10에 들어올 때 의료기구 답 조회 */
    public suspend fun getMedicalDevices(): ApiResult<RecordAnswer<MedicalDeviceRecord>>

    /** 01-10 [다음으로] · [건너뛰기]를 누를 때 의료기구 답 저장, 새 기록에 id를 붙여 돌려줌 */
    public suspend fun saveMedicalDevices(answer: RecordAnswer<MedicalDeviceRecord>): ApiResult<RecordAnswer<MedicalDeviceRecord>>

    /** 01-12에 들어올 때 지금 먹는 약 답 조회 */
    public suspend fun getCurrentMedicationAnswer(): ApiResult<PresenceAnswer>

    /** 01-12 [다음으로] · [건너뛰기]를 누를 때 지금 먹는 약 답 저장 */
    public suspend fun saveCurrentMedicationAnswer(presence: PresenceAnswer): ApiResult<Unit>

    /** 01-12에서 등록한 약을 지울지 묻는 팝업의 [삭제]를 누를 때 약봉투 삭제와 [없어요] 저장을 함께 처리, 실패하면 둘 다 그대로 */
    public suspend fun clearCurrentMedications(): ApiResult<Unit>
}
