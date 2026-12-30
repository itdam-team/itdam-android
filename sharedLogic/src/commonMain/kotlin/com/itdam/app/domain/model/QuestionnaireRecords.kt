package com.itdam.app.domain.model

/** 기록을 여러 개 적는 문진 질문의 답, "있나요?" 답과 적은 기록 목록 */
public data class RecordAnswer<T>(
    public val presence: PresenceAnswer,
    public val records: List<T>,
) {
    public companion object {
        /** 아직 답하지 않은 상태 */
        public fun <T> unanswered(): RecordAnswer<T> = RecordAnswer(PresenceAnswer.UNANSWERED, emptyList())
    }
}

/**
 * 01-05에서 고른 병 하나와 01-06에서 적은 병별 기록, 01-06의 칸은 모두 비워 둘 수 있음
 *
 * @param id 이미 저장된 기록이면 그 기록의 id, 아직 저장하지 않았으면 null
 */
public data class DiseaseRecord(
    public val diseaseName: String,
    public val period: RecordPeriod? = null,
    public val hospitalName: String? = null,
    public val isHospitalUnknown: Boolean = false,
    public val treatment: TreatmentStatus? = null,
    public val id: String? = null,
)

/** 01-06 "지금도 치료받고 있나요?"의 답 */
public enum class TreatmentStatus {
    IN_TREATMENT,
    NOT_TREATED,
    NOT_SURE,
}

/**
 * 01-07 약 반응 기록 하나, 약 이름은 비워 둘 수 있고 증상은 적은 문장 그대로
 *
 * @param id 이미 저장된 기록이면 그 기록의 id, 새로 적은 기록이면 null
 */
public data class DrugReactionRecord(
    public val drugName: String?,
    public val symptom: String,
    public val id: String? = null,
)

/**
 * 01-08 수술 기록 하나
 *
 * @param id 이미 저장된 기록이면 그 기록의 id, 새로 적은 기록이면 null
 */
public data class SurgeryRecord(
    public val name: String,
    public val period: RecordPeriod?,
    public val id: String? = null,
)

/**
 * 01-09 입원 기록 하나, 입원 이유는 적은 문장 그대로
 *
 * @param id 이미 저장된 기록이면 그 기록의 id, 새로 적은 기록이면 null
 */
public data class HospitalizationRecord(
    public val reason: String,
    public val period: RecordPeriod?,
    public val hospitalName: String?,
    public val id: String? = null,
)

/**
 * 01-10 몸 안의 의료기구 기록 하나
 *
 * @param id 이미 저장된 기록이면 그 기록의 id, 새로 적은 기록이면 null
 */
public data class MedicalDeviceRecord(
    public val type: String,
    public val period: RecordPeriod?,
    public val note: String?,
    public val id: String? = null,
)
