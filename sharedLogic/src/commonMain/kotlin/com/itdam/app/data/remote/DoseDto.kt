package com.itdam.app.data.remote

import com.itdam.app.domain.model.DailyMedicationChecks
import com.itdam.app.domain.model.DailyMedicationProgress
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.ScheduledBundle
import com.itdam.app.domain.model.ScheduledMedication
import com.itdam.app.domain.model.TimeSlotMedications
import kotlinx.datetime.LocalDate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** 하루의 약 묶음과 복약 체크, 필요할 때 먹는 약만 든 묶음은 시간대와 따로 [asNeededOnlyBundles]에 옴 */
@Serializable
internal data class DayDosesResponse(
    val date: LocalDate,
    val progress: DayProgressDto,
    @SerialName("has_any_medication") val hasAnyMedication: Boolean,
    val slots: List<DoseSlotDto>,
    @SerialName("prn_only_bundles") val asNeededOnlyBundles: List<DoseBundleDto>,
) {
    fun toDailyChecks(): DailyMedicationChecks {
        val asNeededOnly = TimeSlotMedications(MedicationTimeSlot.AS_NEEDED, asNeededOnlyBundles.map { it.toBundle() })
        return DailyMedicationChecks(
            date = date,
            timeSlots = slots.map { it.toTimeSlot() } + listOf(asNeededOnly).filter { it.bundles.isNotEmpty() },
            progress = progress.toProgress(),
            hasRegisteredMedication = hasAnyMedication,
        )
    }
}

/** 기간의 날짜별 진행도 */
@Serializable
internal data class DoseProgressResponse(
    val days: List<DayProgressDto>,
)

/** 하루의 진행도, 약 하나와 시간대 하나를 한 칸으로 세고 필요할 때 먹는 약은 세지 않음 */
@Serializable
internal data class DayProgressDto(
    val date: LocalDate,
    @SerialName("due_count") val dueCount: Int,
    @SerialName("checked_count") val checkedCount: Int,
    @SerialName("has_appointment") val hasAppointment: Boolean,
) {
    fun toProgress(): DailyMedicationProgress = DailyMedicationProgress(date = date, plannedCount = dueCount, checkedCount = checkedCount)
}

@Serializable
internal data class DoseSlotDto(
    val slot: SlotDto,
    val bundles: List<DoseBundleDto>,
) {
    fun toTimeSlot(): TimeSlotMedications = TimeSlotMedications(timeSlot = slot.toTimeSlot(), bundles = bundles.map { it.toBundle() })
}

@Serializable
internal data class DoseBundleDto(
    @SerialName("bundle_id") val bundleId: Long,
    val name: String,
    @SerialName("meal_relations") val mealRelations: List<MealRelationDto>,
    val medications: List<DoseMedicationDto>,
) {
    fun toBundle(): ScheduledBundle =
        ScheduledBundle(
            id = bundleId.toString(),
            name = name,
            timings = mealRelations.map { it.toTiming() },
            medications = medications.map { it.toMedication() },
        )
}

@Serializable
internal data class DoseMedicationDto(
    @SerialName("medication_id") val medicationId: Long,
    val name: String,
    @SerialName("dose_text") val doseText: String,
    @SerialName("is_prn") val isAsNeeded: Boolean,
    val checked: Boolean,
) {
    fun toMedication(): ScheduledMedication =
        ScheduledMedication(id = medicationId.toString(), name = name, dose = doseText, isAsNeeded = isAsNeeded, isChecked = checked)
}

/**
 * 복약 체크 저장 요청 하나, 범위는 약 하나([medicationId])나 한 시간대의 묶음 하나([bundleId])
 *
 * @param slot 매일 먹는 약을 먹는 시간대, 필요할 때 먹는 약만 체크하면 null
 * @param asNeededMedicationIds 같은 묶음에서 함께 체크할 필요할 때 먹는 약
 */
@Serializable
internal data class DoseCheckRequest(
    val date: LocalDate,
    val scope: DoseCheckScopeDto,
    val slot: SlotDto? = null,
    @SerialName("bundle_id") val bundleId: Long? = null,
    @SerialName("medication_id") val medicationId: Long? = null,
    val checked: Boolean,
    @SerialName("prn_medication_ids") val asNeededMedicationIds: List<Long> = emptyList(),
)

@Serializable
internal enum class DoseCheckScopeDto {
    BUNDLE,
    MEDICATION,
}
