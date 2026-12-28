package com.itdam.app.data.remote

import com.itdam.app.core.network.AppJson
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.map
import com.itdam.app.core.result.safeApiCall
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
import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.encodeToJsonElement

/**
 * 서버에 문진 항목의 답과 기록 저장 · 조회
 *
 * @param onBundlesCleared 서버에서 약 묶음을 모두 지운 뒤 할 일
 */
internal class RemoteQuestionnaireRepository(
    private val client: HttpClient,
    private val onBundlesCleared: () -> Unit,
) : QuestionnaireRepository {
    // 병명으로 병 코드를 찾는 표, 병명 목록을 조회할 때마다 새로 채움
    private var diseaseCodes: Map<String, String>? = null

    override suspend fun getItemStatuses(): ApiResult<Map<QuestionnaireItem, QuestionnaireItemStatus>> =
        safeApiCall<IntakeOverviewResponse> { client.get(INTAKE_PATH) }.map { it.toItemStatuses() }

    override suspend fun getDiseaseNames(): ApiResult<List<String>> =
        safeApiCall<List<DiseaseResponse>> { client.get(DISEASES_PATH) }.map { diseases ->
            diseaseCodes = diseases.associate { it.name to it.code }
            diseases.map { it.name }
        }

    override suspend fun getDiagnosedDiseases(): ApiResult<RecordAnswer<DiseaseRecord>> =
        safeApiCall<IntakeAnswerResponse<DiagnosisResponse>> { client.get(DIAGNOSES_PATH) }
            .map { response -> response.toRecordAnswer { it.toRecord() } }

    override suspend fun saveDiagnosedDiseases(
        presence: PresenceAnswer,
        diseaseNames: List<String>,
    ): ApiResult<Unit> {
        if (presence == PresenceAnswer.YES && diseaseCodes == null) {
            val names = getDiseaseNames()
            if (names !is ApiResult.Success) return names.map { }
        }
        val codes = diseaseCodes.orEmpty()
        // 병만 보내면 앞서 적은 병별 기록은 서버에 그대로 남음
        return safeApiCall<Unit> {
            client.put(DIAGNOSES_PATH) {
                setBody(
                    RecordAnswer(presence, diseaseNames).toRequest { name ->
                        val code = codes[name]
                        DiagnosisSelectionDto(code = code, customName = name.takeIf { code == null })
                    },
                )
            }
        }
    }

    override suspend fun saveDiseaseRecords(records: List<DiseaseRecord>): ApiResult<Unit> =
        safeApiCall<Unit> {
            client.put(DIAGNOSES_PATH) {
                setBodyWithNulls(RecordAnswer(PresenceAnswer.YES, records).toRequest { it.toDto() })
            }
        }

    override suspend fun getDrugReactions(): ApiResult<RecordAnswer<DrugReactionRecord>> =
        safeApiCall<IntakeAnswerResponse<DrugReactionDto>> { client.get(DRUG_REACTIONS_PATH) }
            .map { response -> response.toRecordAnswer { it.toRecord() } }

    override suspend fun saveDrugReactions(answer: RecordAnswer<DrugReactionRecord>): ApiResult<RecordAnswer<DrugReactionRecord>> =
        saveRecords(answer, withoutId = { it.copy(id = null) }) { sending ->
            safeApiCall<IntakeAnswerResponse<DrugReactionDto>> {
                client.put(DRUG_REACTIONS_PATH) { setBodyWithNulls(sending.toRequest { it.toDto() }) }
            }
        }.map { response -> response.toRecordAnswer { it.toRecord() } }

    override suspend fun getSurgeries(): ApiResult<RecordAnswer<SurgeryRecord>> =
        safeApiCall<IntakeAnswerResponse<SurgeryDto>> { client.get(SURGERIES_PATH) }
            .map { response -> response.toRecordAnswer { it.toRecord() } }

    override suspend fun saveSurgeries(answer: RecordAnswer<SurgeryRecord>): ApiResult<RecordAnswer<SurgeryRecord>> =
        saveRecords(answer, withoutId = { it.copy(id = null) }) { sending ->
            safeApiCall<IntakeAnswerResponse<SurgeryDto>> {
                client.put(SURGERIES_PATH) { setBodyWithNulls(sending.toRequest { it.toDto() }) }
            }
        }.map { response -> response.toRecordAnswer { it.toRecord() } }

    override suspend fun getHospitalizations(): ApiResult<RecordAnswer<HospitalizationRecord>> =
        safeApiCall<IntakeAnswerResponse<AdmissionDto>> { client.get(ADMISSIONS_PATH) }
            .map { response -> response.toRecordAnswer { it.toRecord() } }

    override suspend fun saveHospitalizations(answer: RecordAnswer<HospitalizationRecord>): ApiResult<RecordAnswer<HospitalizationRecord>> =
        saveRecords(answer, withoutId = { it.copy(id = null) }) { sending ->
            safeApiCall<IntakeAnswerResponse<AdmissionDto>> {
                client.put(ADMISSIONS_PATH) { setBodyWithNulls(sending.toRequest { it.toDto() }) }
            }
        }.map { response -> response.toRecordAnswer { it.toRecord() } }

    override suspend fun getMedicalDevices(): ApiResult<RecordAnswer<MedicalDeviceRecord>> =
        safeApiCall<IntakeAnswerResponse<ImplantDto>> { client.get(IMPLANTS_PATH) }
            .map { response -> response.toRecordAnswer { it.toRecord() } }

    override suspend fun saveMedicalDevices(answer: RecordAnswer<MedicalDeviceRecord>): ApiResult<RecordAnswer<MedicalDeviceRecord>> =
        saveRecords(answer, withoutId = { it.copy(id = null) }) { sending ->
            safeApiCall<IntakeAnswerResponse<ImplantDto>> {
                client.put(IMPLANTS_PATH) { setBodyWithNulls(sending.toRequest { it.toDto() }) }
            }
        }.map { response -> response.toRecordAnswer { it.toRecord() } }

    override suspend fun getCurrentMedicationAnswer(): ApiResult<PresenceAnswer> =
        safeApiCall<CurrentMedsResponse> { client.get(CURRENT_MEDS_PATH) }.map { it.answer.toPresence() }

    override suspend fun saveCurrentMedicationAnswer(presence: PresenceAnswer): ApiResult<Unit> =
        safeApiCall<Unit> { client.put(CURRENT_MEDS_PATH) { setBody(CurrentMedsRequest(presence.toDto())) } }

    override suspend fun clearCurrentMedications(): ApiResult<Unit> =
        safeApiCall<Unit> {
            client.put(CURRENT_MEDS_PATH) { setBody(CurrentMedsRequest(IntakeAnswerDto.NO, deletesBundles = true)) }
        }.map { onBundlesCleared() }

    /**
     * 기록 저장, 서버에 없는 기록이 있어 거절되면 모두 새 기록으로 한 번 더 저장
     * [없어요]를 저장한 응답만 받지 못했거나 다른 기기에서 기록을 지우면 화면에 없는 기록의 id가 남음
     */
    private suspend fun <T, R> saveRecords(
        answer: RecordAnswer<T>,
        withoutId: (T) -> T,
        save: suspend (RecordAnswer<T>) -> ApiResult<R>,
    ): ApiResult<R> {
        val result = save(answer)
        val isRecordMissing = result is ApiResult.ServerError && result.error.code == NOT_FOUND
        return if (isRecordMissing) save(answer.copy(records = answer.records.map(withoutId))) else result
    }

    /** 비운 칸을 null로 담음, 보내지 않은 칸은 서버가 앞서 저장한 값을 그대로 두어 지워지지 않음 */
    private inline fun <reified T> HttpRequestBuilder.setBodyWithNulls(body: T) {
        setBody<JsonElement>(ExplicitNullJson.encodeToJsonElement(body))
    }

    private companion object {
        const val DISEASES_PATH = "diseases"
        const val INTAKE_PATH = "intake"
        const val DIAGNOSES_PATH = "intake/diagnoses"
        const val DRUG_REACTIONS_PATH = "intake/drug-reactions"
        const val SURGERIES_PATH = "intake/surgeries"
        const val ADMISSIONS_PATH = "intake/admissions"
        const val IMPLANTS_PATH = "intake/implants"
        const val CURRENT_MEDS_PATH = "intake/current-meds"
        const val NOT_FOUND = "NOT_FOUND"

        val ExplicitNullJson = Json(AppJson) { explicitNulls = true }
    }
}
