package com.itdam.app.data.remote

import com.itdam.app.domain.model.Medication
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationBundleInput
import com.itdam.app.domain.model.MedicationInput
import com.itdam.app.domain.model.MedicationStorage
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.MedicationTiming
import kotlinx.datetime.LocalDate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** 약 묶음 하나와 든 약의 조회와 저장 결과 */
@Serializable
internal data class BundleResponse(
    val id: Long,
    val name: String,
    @SerialName("start_date") val startDate: LocalDate,
    val notify: Boolean,
    val medications: List<MedicationResponse>,
) {
    fun toBundle(): MedicationBundle =
        MedicationBundle(
            id = id.toString(),
            name = name,
            startDate = startDate,
            isNotificationEnabled = notify,
            medications = medications.map { it.toMedication() },
        )
}

/** 약 하나의 조회와 저장 결과, 계속 먹는 약과 필요할 때 먹는 약은 [durationDays]가 null */
@Serializable
internal data class MedicationResponse(
    val id: Long,
    val name: String,
    @SerialName("dose_text") val doseText: String,
    @SerialName("duration_days") val durationDays: Int? = null,
    val slots: List<SlotDto>,
    @SerialName("meal_relation") val mealRelation: MealRelationDto? = null,
    val storage: StorageDto? = null,
    val caution: String? = null,
    @SerialName("mfds_item_seq") val drugCode: String? = null,
    @SerialName("image_url") val imageUrl: String? = null,
) {
    fun toMedication(): Medication =
        Medication(
            id = id.toString(),
            name = name,
            dose = doseText,
            timeSlots = slots.map { it.toTimeSlot() }.toSet(),
            timing = mealRelation?.toTiming(),
            days = durationDays,
            storage = storage?.toStorage(),
            caution = caution,
            drugCode = drugCode,
            imageUrl = imageUrl,
        )
}

/** 약 묶음 등록과 전체 수정 요청, [source]는 등록할 때만 보냄 */
@Serializable
internal data class BundleRequest(
    val name: String,
    @SerialName("start_date") val startDate: LocalDate,
    val notify: Boolean,
    val source: BundleSourceDto? = null,
    val medications: List<MedicationRequest>,
)

/** 저장할 약 하나, 새 약은 [id]를 보내지 않음, [drugCode]를 비우면 서버가 약 사진을 지움 */
@Serializable
internal data class MedicationRequest(
    val id: Long? = null,
    val name: String,
    @SerialName("dose_text") val doseText: String,
    @SerialName("duration_days") val durationDays: Int?,
    val continuous: Boolean,
    val slots: List<SlotDto>,
    @SerialName("meal_relation") val mealRelation: MealRelationDto?,
    val storage: StorageDto?,
    val caution: String?,
    @SerialName("mfds_item_seq") val drugCode: String?,
)

/** 약 묶음을 등록한 방법 */
@Serializable
internal enum class BundleSourceDto {
    PHOTO,
    MANUAL,
}

@Serializable
internal enum class SlotDto {
    MORNING,
    LUNCH,
    DINNER,
    BEDTIME,
    PRN,
    ;

    fun toTimeSlot(): MedicationTimeSlot =
        when (this) {
            MORNING -> MedicationTimeSlot.MORNING
            LUNCH -> MedicationTimeSlot.LUNCH
            DINNER -> MedicationTimeSlot.DINNER
            BEDTIME -> MedicationTimeSlot.BEDTIME
            PRN -> MedicationTimeSlot.AS_NEEDED
        }
}

@Serializable
internal enum class MealRelationDto {
    BEFORE,
    AFTER,
    WITH,
    ANY,
    ;

    fun toTiming(): MedicationTiming =
        when (this) {
            BEFORE -> MedicationTiming.BEFORE_MEAL
            AFTER -> MedicationTiming.AFTER_MEAL
            WITH -> MedicationTiming.WITH_MEAL
            ANY -> MedicationTiming.ANY_TIME
        }
}

@Serializable
internal enum class StorageDto {
    ROOM_TEMP,
    ROOM_TEMP_LIGHT_PROTECTED,
    ;

    fun toStorage(): MedicationStorage =
        when (this) {
            ROOM_TEMP -> MedicationStorage.ROOM_TEMPERATURE
            ROOM_TEMP_LIGHT_PROTECTED -> MedicationStorage.ROOM_TEMPERATURE_LIGHT_PROTECTED
        }
}

internal fun MedicationBundleInput.toRequest(source: BundleSourceDto? = null): BundleRequest =
    BundleRequest(
        name = name,
        startDate = startDate,
        notify = isNotificationEnabled,
        source = source,
        medications = medications.map { it.toRequest() },
    )

internal fun MedicationInput.toRequest(): MedicationRequest =
    MedicationRequest(
        id = id?.toLong(),
        name = name,
        doseText = dose,
        durationDays = days,
        continuous = days == null,
        slots = timeSlots.sorted().map { it.toDto() },
        mealRelation = timing?.toDto(),
        storage = storage?.toDto(),
        caution = caution,
        drugCode = drugCode,
    )

internal fun MedicationTimeSlot.toDto(): SlotDto =
    when (this) {
        MedicationTimeSlot.MORNING -> SlotDto.MORNING
        MedicationTimeSlot.LUNCH -> SlotDto.LUNCH
        MedicationTimeSlot.DINNER -> SlotDto.DINNER
        MedicationTimeSlot.BEDTIME -> SlotDto.BEDTIME
        MedicationTimeSlot.AS_NEEDED -> SlotDto.PRN
    }

private fun MedicationTiming.toDto(): MealRelationDto =
    when (this) {
        MedicationTiming.BEFORE_MEAL -> MealRelationDto.BEFORE
        MedicationTiming.WITH_MEAL -> MealRelationDto.WITH
        MedicationTiming.AFTER_MEAL -> MealRelationDto.AFTER
        MedicationTiming.ANY_TIME -> MealRelationDto.ANY
    }

private fun MedicationStorage.toDto(): StorageDto =
    when (this) {
        MedicationStorage.ROOM_TEMPERATURE -> StorageDto.ROOM_TEMP
        MedicationStorage.ROOM_TEMPERATURE_LIGHT_PROTECTED -> StorageDto.ROOM_TEMP_LIGHT_PROTECTED
    }
