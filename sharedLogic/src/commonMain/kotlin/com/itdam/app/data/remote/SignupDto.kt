package com.itdam.app.data.remote

import com.itdam.app.core.error.ApiError
import com.itdam.app.domain.model.AboBloodType
import com.itdam.app.domain.model.BasicInfo
import com.itdam.app.domain.model.ConsentDocument
import com.itdam.app.domain.model.ConsentDocumentType
import com.itdam.app.domain.model.Gender
import com.itdam.app.domain.model.RhType
import com.itdam.app.domain.model.ServiceConsent
import kotlinx.datetime.LocalDate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** 동의 문서 하나, 앱이 모르는 종류가 늘어도 읽을 수 있도록 종류는 글자로 받음 */
@Serializable
internal data class ConsentDocResponse(
    val type: String,
    val version: String,
    val url: String? = null,
) {
    /** 가입할 때 동의받는 문서가 아니면 null */
    fun toConsentDocument(): ConsentDocument? {
        val documentType = ConsentDocumentType.entries.firstOrNull { it.serverName == type } ?: return null
        return ConsentDocument(type = documentType, version = version, url = url?.takeIf { it.isNotBlank() })
    }
}

/** 동의 저장 요청 */
@Serializable
internal data class ConsentsRequest(
    val items: List<ConsentItem>,
)

@Serializable
internal data class ConsentItem(
    val type: String,
    @SerialName("doc_version") val docVersion: String,
)

/** 동의한 줄만 문서 버전과 함께 담음, 만 14세 확인은 문서가 없어 정해진 값을 보냄 */
internal fun ServiceConsent.toRequest(documents: List<ConsentDocument>): ConsentsRequest {
    val agreedTypes =
        buildSet {
            if (termsOfService) add(ConsentDocumentType.TERMS_OF_SERVICE)
            if (privacyPolicy) add(ConsentDocumentType.PRIVACY_POLICY)
            if (healthInformation) add(ConsentDocumentType.HEALTH_INFORMATION)
        }
    val documentItems = documents.filter { it.type in agreedTypes }.map { ConsentItem(type = it.type.serverName, docVersion = it.version) }
    val ageItem = ConsentItem(type = AGE_CONSENT, docVersion = NO_DOCUMENT_VERSION).takeIf { isFourteenOrOlder }
    return ConsentsRequest(items = listOfNotNull(ageItem) + documentItems)
}

/** 동의한 문서 버전이 서버의 현재 버전이 아니라 거절됐는지 */
internal val ApiError.isConsentDocumentChanged: Boolean
    get() = code == VALIDATION_FAILED && NOT_CURRENT_VERSION in fields.values

private val ConsentDocumentType.serverName: String
    get() =
        when (this) {
            ConsentDocumentType.TERMS_OF_SERVICE -> "TERMS"
            ConsentDocumentType.PRIVACY_POLICY -> "PRIVACY"
            ConsentDocumentType.HEALTH_INFORMATION -> "HEALTH_DATA"
        }

private const val VALIDATION_FAILED = "VALIDATION_FAILED"
private const val NOT_CURRENT_VERSION = "not_current"
private const val AGE_CONSENT = "AGE_OVER_14"
private const val NO_DOCUMENT_VERSION = "n/a"

/** 내 정보의 응답 가운데 기본 정보, 아직 저장하지 않았으면 null */
@Serializable
internal data class MyProfileResponse(
    val profile: ProfileDto? = null,
)

/** 기본 정보 저장 요청과 조회 응답, 혈액형을 고르지 않았으면 null */
@Serializable
internal data class ProfileDto(
    val name: String,
    @SerialName("birth_date") val birthDate: LocalDate,
    val sex: SexDto,
    @SerialName("blood_abo") val bloodAbo: BloodAboDto? = null,
    @SerialName("blood_rh") val bloodRh: BloodRhDto? = null,
) {
    fun toBasicInfo(): BasicInfo =
        BasicInfo(
            name = name,
            birthDate = birthDate,
            gender =
                when (sex) {
                    SexDto.M -> Gender.MALE
                    SexDto.F -> Gender.FEMALE
                },
            aboBloodType =
                when (bloodAbo) {
                    BloodAboDto.A -> AboBloodType.A
                    BloodAboDto.B -> AboBloodType.B
                    BloodAboDto.AB -> AboBloodType.AB
                    BloodAboDto.O -> AboBloodType.O
                    BloodAboDto.UNKNOWN, null -> null
                },
            rhType =
                when (bloodRh) {
                    BloodRhDto.POS -> RhType.POSITIVE
                    BloodRhDto.NEG -> RhType.NEGATIVE
                    BloodRhDto.UNKNOWN, null -> null
                },
        )
}

internal fun BasicInfo.toDto(): ProfileDto =
    ProfileDto(
        name = name,
        birthDate = birthDate,
        sex =
            when (gender) {
                Gender.MALE -> SexDto.M
                Gender.FEMALE -> SexDto.F
            },
        bloodAbo =
            when (aboBloodType) {
                AboBloodType.A -> BloodAboDto.A
                AboBloodType.B -> BloodAboDto.B
                AboBloodType.AB -> BloodAboDto.AB
                AboBloodType.O -> BloodAboDto.O
                null -> null
            },
        bloodRh =
            when (rhType) {
                RhType.POSITIVE -> BloodRhDto.POS
                RhType.NEGATIVE -> BloodRhDto.NEG
                null -> null
            },
    )

@Serializable
internal enum class SexDto {
    M,
    F,
}

/** 서버의 ABO 혈액형, [UNKNOWN]은 앱에 없는 값이라 고르지 않은 것으로 봄 */
@Serializable
internal enum class BloodAboDto {
    A,
    B,
    AB,
    O,
    UNKNOWN,
}

/** 서버의 Rh 혈액형, [UNKNOWN]은 앱에 없는 값이라 고르지 않은 것으로 봄 */
@Serializable
internal enum class BloodRhDto {
    POS,
    NEG,
    UNKNOWN,
}
