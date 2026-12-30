package com.itdam.app.data.remote

import com.itdam.app.core.config.AppConfig
import com.itdam.app.core.network.AppJson
import com.itdam.app.core.network.createHttpClient
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.domain.model.AboBloodType
import com.itdam.app.domain.model.BasicInfo
import com.itdam.app.domain.model.ConsentDocument
import com.itdam.app.domain.model.ConsentDocumentType
import com.itdam.app.domain.model.ConsentSaveResult
import com.itdam.app.domain.model.Gender
import com.itdam.app.domain.model.RhType
import com.itdam.app.domain.model.ServiceConsent
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.encodedPath
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/** 응답 본문은 서버 명세 0.3.1의 예시를 따름 */
class RemoteSignupRepositoryTest {
    // 다음 요청의 응답, 테스트마다 바꿈
    private var status = HttpStatusCode.OK
    private var body = ""
    private val engine =
        MockEngine { respond(body, status, headersOf(HttpHeaders.ContentType, "application/json")) }
    private val repository =
        RemoteSignupRepository(createHttpClient(engine = engine, config = AppConfig(baseUrl = "https://example.invalid/", useMock = false)))

    private val lastRequest: HttpRequestData
        get() = engine.requestHistory.last()

    @Test
    fun consentDocuments_keepOnlySignupDocuments() =
        runTest {
            body =
                """
                [{"type":"TERMS","version":"1.0","title":"서비스 이용약관","required":true,"url":"https://example.invalid/terms"},
                {"type":"PRIVACY","version":"1.1","title":"개인정보","required":true,"url":null},
                {"type":"HEALTH_DATA","version":"1.2","title":"건강정보","required":true,"url":""},
                {"type":"DOCTOR_VIEW","version":"1.0","title":"의료진 열람 동의","required":false,"url":null},
                {"type":"NEW_TYPE","version":"1.0","title":"새 문서","required":false,"url":null}]
                """.trimIndent()

            val expected =
                listOf(
                    ConsentDocument(ConsentDocumentType.TERMS_OF_SERVICE, "1.0", "https://example.invalid/terms"),
                    ConsentDocument(ConsentDocumentType.PRIVACY_POLICY, "1.1", null),
                    ConsentDocument(ConsentDocumentType.HEALTH_INFORMATION, "1.2", null),
                )
            assertEquals(ApiResult.Success(expected), repository.getConsentDocuments())
            assertEquals("/consent-docs", lastRequest.url.encodedPath)
        }

    @Test
    fun consent_isSentWithDocumentVersions() =
        runTest {
            body = "[]"

            assertEquals(ApiResult.Success(ConsentSaveResult.SAVED), repository.saveConsent(allAgreed, documents))

            assertEquals(HttpMethod.Post, lastRequest.method)
            assertEquals("/me/consents", lastRequest.url.encodedPath)
            val expected =
                """
                {"items":[{"type":"AGE_OVER_14","doc_version":"n/a"},{"type":"TERMS","doc_version":"1.0"},
                {"type":"PRIVACY","doc_version":"1.1"},{"type":"HEALTH_DATA","doc_version":"1.2"}]}
                """.trimIndent()
            assertEquals(json(expected), lastRequest.json())
        }

    @Test
    fun changedDocument_isToldApartFromOtherRejections() =
        runTest {
            status = HttpStatusCode.BadRequest
            body = """{"code":"VALIDATION_FAILED","message":"현재 동의 문서 버전이 아님","fields":{"items.1.doc_version":"not_current"}}"""
            assertEquals(ApiResult.Success(ConsentSaveResult.DOCUMENTS_CHANGED), repository.saveConsent(allAgreed, documents))

            body = """{"code":"VALIDATION_FAILED","message":"입력 형식 오류","fields":{"items":"invalid"}}"""
            assertIs<ApiResult.ServerError>(repository.saveConsent(allAgreed, documents))

            body = """{"code":"REQUIRED_CONSENTS_MISSING","message":"가입 동의 4개를 한 번에 보내야 함"}"""
            assertIs<ApiResult.ServerError>(repository.saveConsent(allAgreed, documents))
        }

    @Test
    fun basicInfo_isSentInServerFormat() =
        runTest {
            body = """{"signup_step":"DONE","profile":null}"""

            assertEquals(ApiResult.Success(Unit), repository.saveBasicInfo(basicInfo))
            assertEquals(HttpMethod.Put, lastRequest.method)
            assertEquals("/me/profile", lastRequest.url.encodedPath)
            assertEquals(json(PROFILE), lastRequest.json())

            // 고르지 않은 혈액형은 보내지 않음
            repository.saveBasicInfo(basicInfo.copy(aboBloodType = null, rhType = null))
            assertEquals(json("""{"name":"가상 이름","birth_date":"1980-01-09","sex":"F"}"""), lastRequest.json())
        }

    @Test
    fun savedBasicInfo_isRead() =
        runTest {
            body = """{"signup_step":"DONE","profile":$PROFILE}"""

            assertEquals(ApiResult.Success(basicInfo), repository.getBasicInfo())
            assertEquals("/me", lastRequest.url.encodedPath)
        }

    @Test
    fun unknownBloodType_isReadAsNotSelected() =
        runTest {
            body =
                """
                {"signup_step":"DONE","profile":{"name":"가상 이름","birth_date":"1980-01-09","sex":"M",
                "blood_abo":"UNKNOWN","blood_rh":"UNKNOWN"}}
                """.trimIndent()

            val info = repository.getBasicInfo().getOrNull()

            assertEquals(Gender.MALE, info?.gender)
            assertNull(info?.aboBloodType)
            assertNull(info?.rhType)
        }

    @Test
    fun basicInfoBeforeInput_isNullNotFailure() =
        runTest {
            body = """{"signup_step":"PROFILE","profile":null}"""

            assertEquals(ApiResult.Success(null), repository.getBasicInfo())
        }

    private fun json(text: String): JsonElement = Json.parseToJsonElement(text)

    private suspend fun HttpRequestData.json(): JsonElement = AppJson.parseToJsonElement(body.toByteArray().decodeToString())

    private companion object {
        const val PROFILE = """{"name":"가상 이름","birth_date":"1980-01-09","sex":"F","blood_abo":"AB","blood_rh":"NEG"}"""

        val allAgreed =
            ServiceConsent(isFourteenOrOlder = true, termsOfService = true, privacyPolicy = true, healthInformation = true)

        val documents =
            listOf(
                ConsentDocument(ConsentDocumentType.TERMS_OF_SERVICE, version = "1.0", url = null),
                ConsentDocument(ConsentDocumentType.PRIVACY_POLICY, version = "1.1", url = null),
                ConsentDocument(ConsentDocumentType.HEALTH_INFORMATION, version = "1.2", url = null),
            )

        val basicInfo =
            BasicInfo(
                name = "가상 이름",
                birthDate = LocalDate(year = 1980, month = 1, day = 9),
                gender = Gender.FEMALE,
                aboBloodType = AboBloodType.AB,
                rhType = RhType.NEGATIVE,
            )
    }
}
