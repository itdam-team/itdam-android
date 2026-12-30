package com.itdam.app.data.remote

import com.itdam.app.core.time.AppTimeZone
import com.itdam.app.domain.model.BloodPressure
import com.itdam.app.domain.model.BloodSugar
import com.itdam.app.domain.model.BloodSugarTiming
import com.itdam.app.domain.model.MedicationChange
import com.itdam.app.domain.model.NextVisitAnswer
import com.itdam.app.domain.model.VisitCard
import com.itdam.app.domain.model.VisitCardStatus
import com.itdam.app.domain.model.VisitDisease
import com.itdam.app.domain.model.VisitMemo
import com.itdam.app.domain.model.VisitMemoNote
import com.itdam.app.domain.model.VisitSchedule
import com.itdam.app.domain.model.VisitSummary
import com.itdam.app.domain.rule.normalized
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/** 진료 목록의 카드 하나 */
@Serializable
internal data class AppointmentCardResponse(
    val id: Long,
    @SerialName("hospital_text") val hospitalText: String,
    @SerialName("appt_date") val date: LocalDate,
    @SerialName("appt_time") val time: LocalTime? = null,
    val state: AppointmentStateDto,
    @SerialName("has_summary") val hasSummary: Boolean,
) {
    fun toCard(): VisitCard =
        VisitCard(
            id = id.toString(),
            date = date,
            time = time,
            hospitalName = hospitalText,
            status = state.toStatus(),
            hasSummary = hasSummary,
        )
}

@Serializable
internal enum class AppointmentStateDto {
    BEFORE_MEMO,
    MEMO_WRITTEN,
    TODAY,
    STARTED,
    SUMMARIZED,
    PAST_NO_SUMMARY,
    ;

    /** 요약을 저장한 진료와 날짜가 지난 진료는 모두 지난 진료 */
    fun toStatus(): VisitCardStatus =
        when (this) {
            BEFORE_MEMO -> VisitCardStatus.BEFORE_MEMO
            MEMO_WRITTEN -> VisitCardStatus.AFTER_MEMO
            TODAY -> VisitCardStatus.VISIT_DAY
            STARTED -> VisitCardStatus.VISIT_STARTED
            SUMMARIZED, PAST_NO_SUMMARY -> VisitCardStatus.COMPLETED
        }
}

/** 진료 하나, 일정과 질문 · 메모 · 수치 · 요약이 함께 옴 */
@Serializable
internal data class AppointmentResponse(
    val id: Long,
    @SerialName("hospital_text") val hospitalText: String,
    @SerialName("appt_date") val date: LocalDate,
    @SerialName("appt_time") val time: LocalTime? = null,
    @SerialName("disease_choice") val disease: DiseaseChoiceDto? = null,
    @SerialName("custom_disease_name") val customDiseaseName: String? = null,
    @SerialName("prep_note") val prepNote: String? = null,
    val memo: AppointmentMemoDto,
    val vitals: VitalsDto,
    val summary: VisitSummaryResponse? = null,
) {
    fun toSchedule(): VisitSchedule =
        VisitSchedule(
            hospitalText = hospitalText,
            date = date,
            time = time,
            disease = disease?.toDisease(),
            customDiseaseName = customDiseaseName,
            prepNote = prepNote,
        )

    fun toMemo(): VisitMemo =
        VisitMemo(
            questions = memo.questions,
            notes = memo.notes.map { VisitMemoNote(text = it.text, writtenAt = it.writtenAt?.toLocalDateTime(AppTimeZone)) },
            bloodPressure = vitals.bloodPressure?.toBloodPressure(),
            bloodSugar = vitals.glucose?.toBloodSugar(),
        )
}

@Serializable
internal enum class DiseaseChoiceDto {
    HTN,
    DM,
    OTHER,
    ;

    fun toDisease(): VisitDisease =
        when (this) {
            HTN -> VisitDisease.HYPERTENSION
            DM -> VisitDisease.DIABETES
            OTHER -> VisitDisease.OTHER
        }
}

private fun VisitDisease.toDto(): DiseaseChoiceDto =
    when (this) {
        VisitDisease.HYPERTENSION -> DiseaseChoiceDto.HTN
        VisitDisease.DIABETES -> DiseaseChoiceDto.DM
        VisitDisease.OTHER -> DiseaseChoiceDto.OTHER
    }

/** 진료 일정 저장과 수정 요청 */
@Serializable
internal data class AppointmentRequest(
    val kind: AppointmentKindDto,
    @SerialName("hospital_text") val hospitalText: String,
    @SerialName("appt_date") val date: LocalDate,
    @SerialName("appt_time") val time: LocalTime?,
    @SerialName("disease_choice") val disease: DiseaseChoiceDto?,
    @SerialName("custom_disease_name") val customDiseaseName: String?,
    @SerialName("prep_note") val prepNote: String?,
)

/** 일정의 종류, 앱에서는 진료만 만듦 */
@Serializable
internal enum class AppointmentKindDto {
    VISIT,
}

internal fun VisitSchedule.toRequest(): AppointmentRequest =
    normalized().let { schedule ->
        AppointmentRequest(
            kind = AppointmentKindDto.VISIT,
            hospitalText = schedule.hospitalText,
            date = schedule.date,
            time = schedule.time,
            disease = schedule.disease?.toDto(),
            customDiseaseName = schedule.customDiseaseName,
            prepNote = schedule.prepNote,
        )
    }

/**
 * 질문과 메모, 적은 순서대로 담은 항목 목록이고 저장하면 목록 전체가 바뀜
 * 서버는 보내지 않은 칸을 그대로 두므로, 모두 지웠을 때도 빈 목록을 보내도록 기본값을 두지 않음
 */
@Serializable
internal data class AppointmentMemoDto(
    val questions: List<String>,
    @SerialName("memo") val notes: List<MemoNoteDto>,
)

/** 메모 항목 하나, [writtenAt]은 처음 저장한 시각이고 새 항목은 보내지 않으면 서버가 채움 */
@Serializable
internal data class MemoNoteDto(
    val text: String,
    @SerialName("written_at") val writtenAt: Instant? = null,
)

internal fun VisitMemo.toMemoDto(): AppointmentMemoDto =
    normalized().let { memo ->
        AppointmentMemoDto(
            questions = memo.questions,
            notes = memo.notes.map { MemoNoteDto(text = it.text, writtenAt = it.writtenAt?.toInstant(AppTimeZone)) },
        )
    }

/** 진료의 수치, 고른 병에 맞는 것만 옴 */
@Serializable
internal data class VitalsDto(
    @SerialName("bp") val bloodPressure: BloodPressureResponse? = null,
    val glucose: GlucoseDto? = null,
)

@Serializable
internal data class BloodPressureResponse(
    val systolic: Int,
    val diastolic: Int,
) {
    fun toBloodPressure(): BloodPressure = BloodPressure(systolic = systolic, diastolic = diastolic)
}

/** 혈압 저장 요청, [measuredAt]은 잰 시각 칸이 없어 저장하는 시각을 보냄 */
@Serializable
internal data class BloodPressureRequest(
    val systolic: Int,
    val diastolic: Int,
    @SerialName("measured_at") val measuredAt: Instant,
)

/** 혈당, 지우면 두 칸 모두 null */
@Serializable
internal data class GlucoseDto(
    val glucose: Int?,
    val context: GlucoseContextDto?,
) {
    fun toBloodSugar(): BloodSugar? = glucose?.let { BloodSugar(value = it, timing = context?.toTiming()) }
}

@Serializable
internal enum class GlucoseContextDto {
    FASTING,
    POSTPRANDIAL,
    ;

    fun toTiming(): BloodSugarTiming =
        when (this) {
            FASTING -> BloodSugarTiming.FASTING
            POSTPRANDIAL -> BloodSugarTiming.AFTER_MEAL
        }
}

internal fun BloodSugar?.toDto(): GlucoseDto =
    GlucoseDto(
        glucose = this?.value,
        context =
            when (this?.timing) {
                BloodSugarTiming.FASTING -> GlucoseContextDto.FASTING
                BloodSugarTiming.AFTER_MEAL -> GlucoseContextDto.POSTPRANDIAL
                null -> null
            },
    )

/**
 * 저장한 진료 요약
 *
 * @param nextAppointment 이 요약으로 만든 다음 진료, 만들지 않았거나 지웠으면 null
 */
@Serializable
internal data class VisitSummaryResponse(
    @SerialName("heard_explanation") val heardExplanation: String? = null,
    @SerialName("med_change") val medicationChange: MedicationChangeDto? = null,
    @SerialName("next_appt_known") val nextVisitKnown: NextVisitKnownDto? = null,
    @SerialName("todo_note") val nextVisitPrepNote: String? = null,
    @SerialName("next_appointment") val nextAppointment: NextAppointmentDto? = null,
    @SerialName("saved_at") val savedAt: Instant,
) {
    /**
     * [nextPrepNote]는 다음 진료의 지금 준비할 것, 일정 화면에서 고쳤으면 요약에 저장한 값과 다름
     * 다음 진료를 지웠으면 서버가 날짜를 넣지 않은 [있어요]와 같게 주어 날짜와 시각이 비어 있음
     */
    fun toSummary(nextPrepNote: String?): VisitSummary {
        val summary =
            VisitSummary(
                heardExplanation = heardExplanation,
                medicationChange = medicationChange?.toMedicationChange(),
                nextVisit = nextVisitKnown?.toAnswer(),
                savedAt = savedAt.toLocalDateTime(AppTimeZone),
            )
        return when {
            summary.nextVisit != NextVisitAnswer.SCHEDULED -> {
                summary
            }

            nextAppointment != null -> {
                summary.copy(nextVisitDate = nextAppointment.date, nextVisitTime = nextAppointment.time, nextVisitPrepNote = nextPrepNote)
            }

            else -> {
                summary.copy(nextVisitPrepNote = nextVisitPrepNote)
            }
        }
    }
}

@Serializable
internal data class NextAppointmentDto(
    val id: Long,
    @SerialName("appt_date") val date: LocalDate,
    @SerialName("appt_time") val time: LocalTime? = null,
)

/** 진료 요약 저장 요청 */
@Serializable
internal data class VisitSummaryRequest(
    @SerialName("heard_explanation") val heardExplanation: String?,
    @SerialName("med_change") val medicationChange: MedicationChangeDto?,
    @SerialName("next_appt_known") val nextVisitKnown: NextVisitKnownDto?,
    @SerialName("next_appt_date") val nextVisitDate: LocalDate?,
    @SerialName("next_appt_time") val nextVisitTime: LocalTime?,
    @SerialName("todo_note") val nextVisitPrepNote: String?,
)

internal fun VisitSummary.toRequest(): VisitSummaryRequest =
    normalized().let { summary ->
        VisitSummaryRequest(
            heardExplanation = summary.heardExplanation,
            medicationChange = summary.medicationChange?.toDto(),
            nextVisitKnown =
                when (summary.nextVisit) {
                    NextVisitAnswer.SCHEDULED -> NextVisitKnownDto.KNOWN
                    NextVisitAnswer.UNDECIDED -> NextVisitKnownDto.UNKNOWN
                    NextVisitAnswer.NONE -> NextVisitKnownDto.NONE
                    null -> null
                },
            nextVisitDate = summary.nextVisitDate,
            nextVisitTime = summary.nextVisitTime,
            nextVisitPrepNote = summary.nextVisitPrepNote,
        )
    }

/** 약이 바뀌었는지, [UNKNOWN]은 앱에 없는 값이라 고르지 않은 것으로 봄 */
@Serializable
internal enum class MedicationChangeDto {
    CHANGED,
    SAME,
    UNKNOWN,
    ;

    fun toMedicationChange(): MedicationChange? =
        when (this) {
            CHANGED -> MedicationChange.CHANGED
            SAME -> MedicationChange.SAME
            UNKNOWN -> null
        }
}

private fun MedicationChange.toDto(): MedicationChangeDto =
    when (this) {
        MedicationChange.CHANGED -> MedicationChangeDto.CHANGED
        MedicationChange.SAME -> MedicationChangeDto.SAME
    }

@Serializable
internal enum class NextVisitKnownDto {
    KNOWN,
    UNKNOWN,
    NONE,
    ;

    fun toAnswer(): NextVisitAnswer =
        when (this) {
            KNOWN -> NextVisitAnswer.SCHEDULED
            UNKNOWN -> NextVisitAnswer.UNDECIDED
            NONE -> NextVisitAnswer.NONE
        }
}
