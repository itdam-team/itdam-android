package com.itdam.app.data.remote

import com.itdam.app.core.config.AppConfig
import com.itdam.app.core.network.createHttpClient
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.domain.model.AboBloodType
import com.itdam.app.domain.model.BasicInfo
import com.itdam.app.domain.model.ConsentSaveResult
import com.itdam.app.domain.model.Gender
import com.itdam.app.domain.model.HealthCard
import com.itdam.app.domain.model.HealthCardEntryState
import com.itdam.app.domain.model.HealthCardSection
import com.itdam.app.domain.model.HealthCardSharingItem
import com.itdam.app.domain.model.HealthCardSharingSettings
import com.itdam.app.domain.model.MedicalHistoryItem
import com.itdam.app.domain.model.RecordPeriod
import com.itdam.app.domain.model.RhType
import com.itdam.app.domain.model.ShareLink
import com.itdam.app.domain.model.ShareLinkIssue
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.encodedPath
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** 응답 본문은 서버 명세 0.3.1의 예시를 따르고 약 이름은 가상 이름으로 바꿈 */
class RemoteHealthCardRepositoriesTest {
    private val responses = mutableMapOf<String, Pair<HttpStatusCode, String>>()
    private val changes = mutableListOf<Pair<String, String>>()
    private val engine =
        MockEngine { request ->
            val key = "${request.method.value} ${request.url.encodedPath}"
            if (request.method != HttpMethod.Get) changes += key to request.body.toByteArray().decodeToString()
            val (status, body) = responses[key] ?: (HttpStatusCode.OK to "{}")
            respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
        }
    private val client = createHttpClient(engine = engine, config = AppConfig(baseUrl = "https://example.invalid/", useMock = false))
    private val healthCard = RemoteHealthCardRepository(client)
    private val sharing = RemoteHealthCardSharingRepository(client)
    private val shareLink = RemoteShareLinkRepository(client)

    @Test
    fun card_showsNamesStatesAndVisibleItems() =
        runTest {
            answer("GET /health-card", card())

            val expected =
                HealthCard(
                    basicInfo = BasicInfo("홍길동", LocalDate(1958, 3, 2), Gender.MALE, AboBloodType.A, RhType.POSITIVE),
                    diseases = HealthCardSection(HealthCardEntryState.ENTERED, listOf("가상병 가", "가상병 나")),
                    // 같은 이름은 하나로 합침
                    drugReactions = HealthCardSection(HealthCardEntryState.ENTERED, listOf("가상약X정")),
                    unnamedDrugReactionCount = 1,
                    medicalHistory =
                        HealthCardSection(
                            HealthCardEntryState.ENTERED,
                            listOf(
                                MedicalHistoryItem("가상 수술", null),
                                MedicalHistoryItem("가상 이유", RecordPeriod.WithinFiveYears),
                                MedicalHistoryItem("가상 기구", RecordPeriod.Year(2021)),
                            ),
                        ),
                    medications = HealthCardSection(HealthCardEntryState.ENTERED, listOf("가상약Y정")),
                    // 서버가 다른 시간대로 줘도 앱 기준 시간대의 날짜
                    lastModifiedOn = LocalDate(2026, 11, 21),
                    visibleItems = HealthCardSharingItem.entries.toSet() - HealthCardSharingItem.MEDICAL_HISTORY,
                )
            assertEquals(ApiResult.Success(expected), healthCard.getHealthCard())
        }

    @Test
    fun noneAndNotEntered_areDistinguished() =
        runTest {
            answer(
                "GET /health-card",
                card(
                    diagnoses = """{"state":"NONE","items":[]}""",
                    medications = """{"state":"NOT_ENTERED","items":[]}""",
                ),
            )

            val card = healthCard.getHealthCard().getOrNull()!!

            assertEquals(HealthCardSection(HealthCardEntryState.NONE), card.diseases)
            assertEquals(HealthCardSection(HealthCardEntryState.NOT_ENTERED), card.medications)
        }

    @Test
    fun settings_showConsentDateAndItems() =
        runTest {
            answer("GET /share-settings", settings(consent = """{"agreed_at":"2026-12-02T00:10:00+09:00","doc_version":"2026-12-01"}"""))
            assertEquals(
                ApiResult.Success(
                    HealthCardSharingSettings(
                        consentedOn = LocalDate(2026, 12, 2),
                        visibleItems = setOf(HealthCardSharingItem.MEDICATIONS, HealthCardSharingItem.DISEASES),
                        linkValidFor = 10.minutes,
                        viewableFor = 30.minutes,
                    ),
                ),
                sharing.getSharingSettings(),
            )

            answer("GET /share-settings", settings(consent = "null"))
            assertEquals(null, sharing.getSharingSettings().getOrNull()!!.consentedOn)
        }

    @Test
    fun settings_loadWithoutViewableTime() =
        runTest {
            answer("GET /share-settings", settings(consent = "null", viewableTime = ""))

            val settings = sharing.getSharingSettings().getOrNull()!!

            assertEquals(null, settings.viewableFor)
            assertEquals(10.minutes, settings.linkValidFor)
        }

    @Test
    fun savingItems_sendsAllFive() =
        runTest {
            sharing.saveVisibleItems(setOf(HealthCardSharingItem.BLOOD_TYPE, HealthCardSharingItem.DRUG_REACTIONS))
            assertChanges(
                "PUT /share-settings" to
                    """{"show_blood_type":true,"show_medications":false,"show_drug_reactions":true,"show_diagnoses":false,
                    "show_history":false}""",
            )
        }

    @Test
    fun agreeing_sendsVersionReadBefore() =
        runTest {
            answer(
                "GET /consent-docs",
                """[{"type":"TERMS","version":"2026-12-01","title":"약관","required":true,"url":null},
                {"type":"DOCTOR_VIEW","version":"2026-12-05","title":"의료진 열람 동의","required":false,"url":null}]""",
            )
            answer("POST /me/consents", "[]")

            assertEquals(ApiResult.Success("2026-12-05"), sharing.getConsentDocumentVersion())
            assertEquals(ApiResult.Success(ConsentSaveResult.SAVED), sharing.agreeToDoctorView("2026-12-05"))

            assertChanges("POST /me/consents" to """{"items":[{"type":"DOCTOR_VIEW","doc_version":"2026-12-05"}]}""")
        }

    @Test
    fun agreeingToOutdatedDocument_isNotSavedAndNotFailure() =
        runTest {
            answer(
                "POST /me/consents",
                """{"code":"VALIDATION_FAILED","message":"","fields":{"items.0.doc_version":"not_current"}}""",
                HttpStatusCode.BadRequest,
            )
            assertEquals(ApiResult.Success(ConsentSaveResult.DOCUMENTS_CHANGED), sharing.agreeToDoctorView("2026-12-01"))

            answer("POST /me/consents", ERROR, HttpStatusCode.InternalServerError)
            assertIs<ApiResult.ServerError>(sharing.agreeToDoctorView("2026-12-01"))
        }

    @Test
    fun consentDocument_failsWhenMissing() =
        runTest {
            answer("GET /consent-docs", "[]")
            assertIs<ApiResult.UnknownError>(sharing.getConsentDocumentVersion())

            answer("GET /consent-docs", ERROR, HttpStatusCode.InternalServerError)
            assertIs<ApiResult.ServerError>(sharing.getConsentDocumentVersion())
        }

    @Test
    fun withdrawing_deletesOnlyDoctorViewConsent() =
        runTest {
            answer("DELETE /me/consents/DOCTOR_VIEW", "", HttpStatusCode.NoContent)
            assertEquals(ApiResult.Success(Unit), sharing.withdrawDoctorViewConsent())
            assertEquals(listOf("DELETE /me/consents/DOCTOR_VIEW"), changes.map { it.first })
        }

    @Test
    fun shareLink_isIssuedOrExplainsWhyNot() =
        runTest {
            answer(
                "POST /share-links",
                """{"url":"https://example.invalid/r/token","expires_at":"2026-11-22T14:10:00+09:00","ttl_minutes":10}""",
                HttpStatusCode.Created,
            )
            val link = ShareLink("https://example.invalid/r/token", Instant.parse("2026-11-22T05:10:00Z"), 10.minutes)
            assertEquals(ApiResult.Success(ShareLinkIssue.Issued(link)), shareLink.issueShareLink())

            answer("POST /share-links", """{"code":"DOCTOR_VIEW_CONSENT_REQUIRED","message":""}""", HttpStatusCode.Conflict)
            assertEquals(ApiResult.Success(ShareLinkIssue.ConsentRequired), shareLink.issueShareLink())

            answer("POST /share-links", """{"code":"NO_VISIBLE_ITEMS","message":""}""", HttpStatusCode.Conflict)
            assertEquals(ApiResult.Success(ShareLinkIssue.NoVisibleItems), shareLink.issueShareLink())

            answer("POST /share-links", ERROR, HttpStatusCode.InternalServerError)
            assertIs<ApiResult.ServerError>(shareLink.issueShareLink())
        }

    private fun answer(
        request: String,
        body: String,
        status: HttpStatusCode = HttpStatusCode.OK,
    ) {
        responses[request] = status to body
    }

    private fun assertChanges(vararg expected: Pair<String, String>) {
        assertEquals(
            expected.map { (request, body) -> request to Json.parseToJsonElement(body) },
            changes.map { (request, body) -> request to Json.parseToJsonElement(body) },
        )
    }

    private fun settings(
        consent: String,
        viewableTime: String = ""","view_minutes":30""",
    ) = """{"show_blood_type":false,"show_medications":true,"show_drug_reactions":false,"show_diagnoses":true,"show_history":false,
        "doctor_view_consent":$consent,"ttl_minutes":10$viewableTime}"""

    private fun card(
        diagnoses: String =
            """{"state":"ENTERED","items":[{"name":"가상병 가","period":{"type":"YEAR","year":2022},"hospital_name":"예시의원"},
            {"name":"가상병 나","period":null,"hospital_name":null}]}""",
        medications: String =
            """{"state":"ENTERED","items":[{"name":"가상약Y정","dose_text":"1정","meal_relation":"BEFORE","slots":["MORNING"]},
            {"name":"가상약Y정","dose_text":"2정","meal_relation":null,"slots":["PRN"]}]}""",
    ) = """{"profile":{"name":"홍길동","birth_date":"1958-03-02","sex":"M","blood_abo":"A","blood_rh":"POS"},
        "diagnoses":$diagnoses,"medications":$medications,
        "drug_reactions":{"state":"ENTERED","drug_names":["가상약X정","가상약X정"],"unnamed_count":1},
        "history":{"state":"ENTERED","surgeries":[{"name":"가상 수술","period":null}],
        "admissions":[{"reason":"가상 이유","period":{"type":"WITHIN_5Y"},"hospital_name":null}],
        "implants":[{"device_type":"가상 기구","period":{"type":"YEAR","year":2021},"note":null}]},
        "last_updated_at":"2026-11-20T15:30:00Z","intake":{"completed_count":3,"total":4,"next_unanswered":"DRUG_REACTION"},
        "doctor_view_consented":true,"today_appointment_exists":false,
        "share_settings":{"show_blood_type":true,"show_medications":true,"show_drug_reactions":true,"show_diagnoses":true,
        "show_history":false}}"""

    private companion object {
        const val ERROR = """{"code":"INTERNAL_ERROR","message":"확인용 실패"}"""
    }
}
