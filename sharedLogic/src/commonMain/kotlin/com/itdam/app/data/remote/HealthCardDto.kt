package com.itdam.app.data.remote

import com.itdam.app.core.time.AppTimeZone
import com.itdam.app.domain.model.HealthCard
import com.itdam.app.domain.model.HealthCardEntryState
import com.itdam.app.domain.model.HealthCardSection
import com.itdam.app.domain.model.HealthCardSharingItem
import com.itdam.app.domain.model.HealthCardSharingSettings
import com.itdam.app.domain.model.MedicalHistoryItem
import com.itdam.app.domain.model.ShareLink
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** 건강 카드 내용, 문진 항목의 진행은 01-04와 같은 기준으로 세도록 여기서 읽지 않음 */
@Serializable
internal data class HealthCardResponse(
    val profile: ProfileDto,
    val diagnoses: CardDiagnosesDto,
    @SerialName("drug_reactions") val drugReactions: CardDrugReactionsDto,
    val history: CardHistoryDto,
    val medications: CardMedicationsDto,
    @SerialName("last_updated_at") val lastUpdatedAt: Instant,
    @SerialName("share_settings") val shareSettings: VisibleItemsDto,
) {
    fun toHealthCard(): HealthCard =
        HealthCard(
            basicInfo = profile.toBasicInfo(),
            diseases = HealthCardSection(diagnoses.state.toEntryState(), diagnoses.items.map { it.name }),
            // 카드에는 증상 · 용법이 없어 같은 이름이 여러 개면 차이를 알 수 없으므로 하나로 합침
            drugReactions = HealthCardSection(drugReactions.state.toEntryState(), drugReactions.drugNames.distinct()),
            unnamedDrugReactionCount = drugReactions.unnamedCount,
            medicalHistory = HealthCardSection(history.state.toEntryState(), history.toItems()),
            medications = HealthCardSection(medications.state.toEntryState(), medications.items.map { it.name }.distinct()),
            lastModifiedOn = lastUpdatedAt.toLocalDateTime(AppTimeZone).date,
            visibleItems = shareSettings.toItems(),
        )
}

@Serializable
internal enum class CardEntryStateDto {
    ENTERED,
    NONE,
    NOT_ENTERED,
    ;

    fun toEntryState(): HealthCardEntryState =
        when (this) {
            ENTERED -> HealthCardEntryState.ENTERED
            NONE -> HealthCardEntryState.NONE
            NOT_ENTERED -> HealthCardEntryState.NOT_ENTERED
        }
}

@Serializable
internal data class CardDiagnosesDto(
    val state: CardEntryStateDto,
    val items: List<CardNameDto>,
)

/** 병이나 약의 이름, 카드에 보여 주지 않는 시기 · 병원 · 용법은 읽지 않음 */
@Serializable
internal data class CardNameDto(
    val name: String,
)

@Serializable
internal data class CardDrugReactionsDto(
    val state: CardEntryStateDto,
    @SerialName("drug_names") val drugNames: List<String>,
    @SerialName("unnamed_count") val unnamedCount: Int,
)

@Serializable
internal data class CardHistoryDto(
    val state: CardEntryStateDto,
    val surgeries: List<CardSurgeryDto>,
    val admissions: List<CardAdmissionDto>,
    val implants: List<CardImplantDto>,
) {
    fun toItems(): List<MedicalHistoryItem> =
        surgeries.map { MedicalHistoryItem(it.name, it.period?.toRecordPeriod()) } +
            admissions.map { MedicalHistoryItem(it.reason, it.period?.toRecordPeriod()) } +
            implants.map { MedicalHistoryItem(it.deviceType, it.period?.toRecordPeriod()) }
}

@Serializable
internal data class CardSurgeryDto(
    val name: String,
    val period: PeriodDto? = null,
)

@Serializable
internal data class CardAdmissionDto(
    val reason: String,
    val period: PeriodDto? = null,
)

@Serializable
internal data class CardImplantDto(
    @SerialName("device_type") val deviceType: String,
    val period: PeriodDto? = null,
)

@Serializable
internal data class CardMedicationsDto(
    val state: CardEntryStateDto,
    val items: List<CardNameDto>,
)

/** QR로 보여 줄 항목, 저장할 때도 다섯 개를 모두 보냄 */
@Serializable
internal data class VisibleItemsDto(
    @SerialName("show_blood_type") val bloodType: Boolean,
    @SerialName("show_medications") val medications: Boolean,
    @SerialName("show_drug_reactions") val drugReactions: Boolean,
    @SerialName("show_diagnoses") val diseases: Boolean,
    @SerialName("show_history") val medicalHistory: Boolean,
) {
    fun toItems(): Set<HealthCardSharingItem> =
        buildSet {
            if (bloodType) add(HealthCardSharingItem.BLOOD_TYPE)
            if (medications) add(HealthCardSharingItem.MEDICATIONS)
            if (drugReactions) add(HealthCardSharingItem.DRUG_REACTIONS)
            if (diseases) add(HealthCardSharingItem.DISEASES)
            if (medicalHistory) add(HealthCardSharingItem.MEDICAL_HISTORY)
        }
}

internal fun Set<HealthCardSharingItem>.toDto(): VisibleItemsDto =
    VisibleItemsDto(
        bloodType = HealthCardSharingItem.BLOOD_TYPE in this,
        medications = HealthCardSharingItem.MEDICATIONS in this,
        drugReactions = HealthCardSharingItem.DRUG_REACTIONS in this,
        diseases = HealthCardSharingItem.DISEASES in this,
        medicalHistory = HealthCardSharingItem.MEDICAL_HISTORY in this,
    )

/** 공개 설정, 동의 전이면 [consent]가 null, [viewableMinutes]는 웹 레포트가 처음 연 때부터 열려 있는 시간 */
@Serializable
internal data class ShareSettingsResponse(
    @SerialName("show_blood_type") val bloodType: Boolean,
    @SerialName("show_medications") val medications: Boolean,
    @SerialName("show_drug_reactions") val drugReactions: Boolean,
    @SerialName("show_diagnoses") val diseases: Boolean,
    @SerialName("show_history") val medicalHistory: Boolean,
    @SerialName("doctor_view_consent") val consent: DoctorViewConsentDto? = null,
    @SerialName("ttl_minutes") val linkValidMinutes: Int,
    @SerialName("view_minutes") val viewableMinutes: Int? = null,
) {
    fun toSettings(): HealthCardSharingSettings =
        HealthCardSharingSettings(
            consentedOn = consent?.agreedAt?.toLocalDateTime(AppTimeZone)?.date,
            visibleItems = VisibleItemsDto(bloodType, medications, drugReactions, diseases, medicalHistory).toItems(),
            linkValidFor = linkValidMinutes.minutes,
            viewableFor = viewableMinutes?.minutes,
        )
}

@Serializable
internal data class DoctorViewConsentDto(
    @SerialName("agreed_at") val agreedAt: Instant,
)

/** 발급한 열람 링크 */
@Serializable
internal data class ShareLinkResponse(
    val url: String,
    @SerialName("expires_at") val expiresAt: Instant,
    @SerialName("ttl_minutes") val validMinutes: Int,
) {
    fun toShareLink(): ShareLink = ShareLink(url = url, expiresAt = expiresAt, validFor = validMinutes.minutes)
}
