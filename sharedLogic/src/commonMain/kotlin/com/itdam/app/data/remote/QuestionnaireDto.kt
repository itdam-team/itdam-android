package com.itdam.app.data.remote

import com.itdam.app.domain.model.DiseaseRecord
import com.itdam.app.domain.model.DrugReactionRecord
import com.itdam.app.domain.model.HospitalizationRecord
import com.itdam.app.domain.model.MedicalDeviceRecord
import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.model.QuestionnaireItemStatus
import com.itdam.app.domain.model.RecordAnswer
import com.itdam.app.domain.model.RecordPeriod
import com.itdam.app.domain.model.SurgeryRecord
import com.itdam.app.domain.model.TreatmentStatus
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** 고를 수 있는 병 하나 */
@Serializable
internal data class DiseaseResponse(
    val code: String,
    val name: String,
)

/** 문진 항목 네 개의 상태 */
@Serializable
internal data class IntakeOverviewResponse(
    val items: List<IntakeItemStatusDto>,
) {
    fun toItemStatuses(): Map<QuestionnaireItem, QuestionnaireItemStatus> =
        items.mapNotNull { item -> item.item?.let { it.toQuestionnaireItem() to item.status.toItemStatus() } }.toMap()
}

/** 항목 하나의 상태, 앱이 모르는 항목이 늘어도 읽을 수 있도록 [item]은 비울 수 있음 */
@Serializable
internal data class IntakeItemStatusDto(
    val item: IntakeItemDto? = null,
    val status: IntakeStatusDto,
)

@Serializable
internal enum class IntakeItemDto {
    DIAGNOSIS,
    DRUG_REACTION,
    SURGERY_ADMISSION,
    CURRENT_MEDS,
    ;

    fun toQuestionnaireItem(): QuestionnaireItem =
        when (this) {
            DIAGNOSIS -> QuestionnaireItem.DIAGNOSED_DISEASE
            DRUG_REACTION -> QuestionnaireItem.DRUG_REACTION
            SURGERY_ADMISSION -> QuestionnaireItem.SURGERY_HOSPITALIZATION
            CURRENT_MEDS -> QuestionnaireItem.CURRENT_MEDICATION
        }
}

@Serializable
internal enum class IntakeStatusDto {
    ANSWERED,
    SKIPPED,
    UNANSWERED,
    ;

    fun toItemStatus(): QuestionnaireItemStatus =
        when (this) {
            ANSWERED -> QuestionnaireItemStatus.COMPLETED
            SKIPPED -> QuestionnaireItemStatus.SKIPPED
            UNANSWERED -> QuestionnaireItemStatus.UNANSWERED
        }
}

/** 서버의 "있나요?" 답, [DONT_KNOW]는 앱에 없는 값이라 답하지 않은 것으로 봄 */
@Serializable
internal enum class IntakeAnswerDto {
    YES,
    NO,
    SKIPPED,
    DONT_KNOW,
}

/** 아직 답하지 않았으면 null */
internal fun IntakeAnswerDto?.toPresence(): PresenceAnswer =
    when (this) {
        IntakeAnswerDto.YES -> PresenceAnswer.YES
        IntakeAnswerDto.NO -> PresenceAnswer.NO
        IntakeAnswerDto.SKIPPED -> PresenceAnswer.SKIPPED
        IntakeAnswerDto.DONT_KNOW, null -> PresenceAnswer.UNANSWERED
    }

internal fun PresenceAnswer.toDto(): IntakeAnswerDto =
    when (this) {
        PresenceAnswer.YES -> IntakeAnswerDto.YES
        PresenceAnswer.NO -> IntakeAnswerDto.NO
        PresenceAnswer.SKIPPED -> IntakeAnswerDto.SKIPPED
        PresenceAnswer.UNANSWERED -> throw IllegalArgumentException("미응답은 저장할 수 없음")
    }

/** 기록이 있는 질문의 답 조회와 저장 결과 */
@Serializable
internal data class IntakeAnswerResponse<T>(
    val answer: IntakeAnswerDto? = null,
    val items: List<T>,
) {
    fun <R> toRecordAnswer(transform: (T) -> R): RecordAnswer<R> = RecordAnswer(answer.toPresence(), items.map(transform))
}

/** 기록이 있는 질문의 답 저장 요청 */
@Serializable
internal data class IntakeAnswerRequest<T>(
    val answer: IntakeAnswerDto,
    val items: List<T>,
)

/** [있어요]일 때만 기록을 보냄 */
internal fun <T, R> RecordAnswer<T>.toRequest(transform: (T) -> R): IntakeAnswerRequest<R> =
    IntakeAnswerRequest(
        answer = presence.toDto(),
        items = if (presence == PresenceAnswer.YES) records.map(transform) else emptyList(),
    )

/** 시기, [year]는 [type]이 연도일 때만 있음 */
@Serializable
internal data class PeriodDto(
    val type: PeriodTypeDto,
    val year: Int? = null,
) {
    fun toRecordPeriod(): RecordPeriod? =
        when (type) {
            PeriodTypeDto.YEAR -> year?.let { RecordPeriod.Year(it) }
            PeriodTypeDto.WITHIN_5Y -> RecordPeriod.WithinFiveYears
            PeriodTypeDto.Y5_TO_10 -> RecordPeriod.FiveToTenYears
            PeriodTypeDto.OVER_10Y -> RecordPeriod.OverTenYears
            PeriodTypeDto.UNKNOWN -> RecordPeriod.Unknown
        }
}

@Serializable
internal enum class PeriodTypeDto {
    YEAR,
    WITHIN_5Y,
    Y5_TO_10,
    OVER_10Y,
    UNKNOWN,
}

internal fun RecordPeriod.toDto(): PeriodDto =
    when (this) {
        is RecordPeriod.Year -> PeriodDto(type = PeriodTypeDto.YEAR, year = year)
        RecordPeriod.WithinFiveYears -> PeriodDto(type = PeriodTypeDto.WITHIN_5Y)
        RecordPeriod.FiveToTenYears -> PeriodDto(type = PeriodTypeDto.Y5_TO_10)
        RecordPeriod.OverTenYears -> PeriodDto(type = PeriodTypeDto.OVER_10Y)
        RecordPeriod.Unknown -> PeriodDto(type = PeriodTypeDto.UNKNOWN)
    }

/** 약 반응 기록 하나, 새 기록은 [id]를 보내지 않음 */
@Serializable
internal data class DrugReactionDto(
    val id: Long? = null,
    @SerialName("drug_name") val drugName: String?,
    val symptom: String,
) {
    fun toRecord(): DrugReactionRecord = DrugReactionRecord(drugName = drugName, symptom = symptom, id = id?.toString())
}

internal fun DrugReactionRecord.toDto(): DrugReactionDto = DrugReactionDto(id = id?.toLong(), drugName = drugName, symptom = symptom)

/** 수술 기록 하나, 새 기록은 [id]를 보내지 않음 */
@Serializable
internal data class SurgeryDto(
    val id: Long? = null,
    val name: String,
    val period: PeriodDto?,
) {
    fun toRecord(): SurgeryRecord = SurgeryRecord(name = name, period = period?.toRecordPeriod(), id = id?.toString())
}

internal fun SurgeryRecord.toDto(): SurgeryDto = SurgeryDto(id = id?.toLong(), name = name, period = period?.toDto())

/** 입원 기록 하나, 새 기록은 [id]를 보내지 않음 */
@Serializable
internal data class AdmissionDto(
    val id: Long? = null,
    val reason: String,
    val period: PeriodDto?,
    @SerialName("hospital_name") val hospitalName: String?,
) {
    fun toRecord(): HospitalizationRecord =
        HospitalizationRecord(reason = reason, period = period?.toRecordPeriod(), hospitalName = hospitalName, id = id?.toString())
}

internal fun HospitalizationRecord.toDto(): AdmissionDto =
    AdmissionDto(id = id?.toLong(), reason = reason, period = period?.toDto(), hospitalName = hospitalName)

/** 의료기구 기록 하나, 새 기록은 [id]를 보내지 않음 */
@Serializable
internal data class ImplantDto(
    val id: Long? = null,
    @SerialName("device_type") val deviceType: String,
    val period: PeriodDto?,
    val note: String?,
) {
    fun toRecord(): MedicalDeviceRecord =
        MedicalDeviceRecord(type = deviceType, period = period?.toRecordPeriod(), note = note, id = id?.toString())
}

internal fun MedicalDeviceRecord.toDto(): ImplantDto =
    ImplantDto(id = id?.toLong(), deviceType = type, period = period?.toDto(), note = note)

/** 진단받은 병과 병별 기록 조회 */
@Serializable
internal data class DiagnosisResponse(
    val id: Long,
    val name: String,
    val period: PeriodDto? = null,
    @SerialName("hospital_name") val hospitalName: String? = null,
    @SerialName("hospital_unknown") val isHospitalUnknown: Boolean = false,
    @SerialName("treatment_status") val treatment: TreatmentStatusDto? = null,
) {
    fun toRecord(): DiseaseRecord =
        DiseaseRecord(
            diseaseName = name,
            period = period?.toRecordPeriod(),
            hospitalName = hospitalName,
            isHospitalUnknown = isHospitalUnknown,
            treatment =
                when (treatment) {
                    TreatmentStatusDto.TREATING -> TreatmentStatus.IN_TREATMENT
                    TreatmentStatusDto.NOT_TREATING -> TreatmentStatus.NOT_TREATED
                    TreatmentStatusDto.UNKNOWN -> TreatmentStatus.NOT_SURE
                    null -> null
                },
            id = id.toString(),
        )
}

@Serializable
internal enum class TreatmentStatusDto {
    TREATING,
    NOT_TREATING,
    UNKNOWN,
}

/** 고른 병 하나, 목록의 병은 [code]로 보내고 직접 적은 병은 [customName]으로 보냄 */
@Serializable
internal data class DiagnosisSelectionDto(
    @SerialName("disease_code") val code: String? = null,
    @SerialName("custom_name") val customName: String? = null,
)

/** 병별 기록 저장 요청 하나, 어느 병인지는 [id]로 알림 */
@Serializable
internal data class DiagnosisRecordDto(
    val id: Long,
    val period: PeriodDto?,
    @SerialName("hospital_name") val hospitalName: String?,
    @SerialName("hospital_unknown") val isHospitalUnknown: Boolean,
    @SerialName("treatment_status") val treatment: TreatmentStatusDto?,
)

internal fun DiseaseRecord.toDto(): DiagnosisRecordDto =
    DiagnosisRecordDto(
        id = requireNotNull(id) { "저장한 병의 기록만 저장할 수 있음" }.toLong(),
        period = period?.toDto(),
        hospitalName = hospitalName,
        isHospitalUnknown = isHospitalUnknown,
        treatment =
            when (treatment) {
                TreatmentStatus.IN_TREATMENT -> TreatmentStatusDto.TREATING
                TreatmentStatus.NOT_TREATED -> TreatmentStatusDto.NOT_TREATING
                TreatmentStatus.NOT_SURE -> TreatmentStatusDto.UNKNOWN
                null -> null
            },
    )

/** 지금 먹는 약 답 조회, 함께 오는 약 묶음은 읽지 않음 */
@Serializable
internal data class CurrentMedsResponse(
    val answer: IntakeAnswerDto? = null,
)

/** 지금 먹는 약 답 저장 요청, [deletesBundles]면 등록한 약 묶음도 함께 지움 */
@Serializable
internal data class CurrentMedsRequest(
    val answer: IntakeAnswerDto,
    @SerialName("delete_registered_bundles") val deletesBundles: Boolean = false,
)
