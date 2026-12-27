package com.itdam.app.data.remote

import com.itdam.app.core.config.AppConfig
import com.itdam.app.core.network.AppJson
import com.itdam.app.core.network.createHttpClient
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** 응답 본문은 서버 명세 0.3.1의 예시를 따름 */
class RemoteQuestionnaireRepositoryTest {
    // 다음 요청의 응답, 테스트마다 바꿈
    private var status = HttpStatusCode.OK
    private var body = ""
    private var clearedCount = 0

    // 저장된 기록의 id가 든 요청을 없는 기록으로 보고 거절할지
    private var rejectsSavedIds = false
    private val engine =
        MockEngine { request ->
            val responseBody = if (request.url.encodedPath == "/diseases") DISEASES else body
            if (rejectsSavedIds && "\"id\":" in request.body.toByteArray().decodeToString()) {
                return@MockEngine respond(MISSING_RECORD, HttpStatusCode.NotFound, headersOf(HttpHeaders.ContentType, "application/json"))
            }
            respond(responseBody, status, headersOf(HttpHeaders.ContentType, "application/json"))
        }
    private val repository =
        RemoteQuestionnaireRepository(
            client = createHttpClient(engine = engine, config = AppConfig(baseUrl = "https://example.invalid/", useMock = false)),
            onBundlesCleared = { clearedCount++ },
        )

    private val lastRequest: HttpRequestData
        get() = engine.requestHistory.last()

    @Test
    fun itemStatuses_ignoreUnknownItems() =
        runTest {
            body =
                """
                {"items":[{"item":"DIAGNOSIS","status":"ANSWERED"},{"item":"DRUG_REACTION","status":"SKIPPED"},
                {"item":"SURGERY_ADMISSION","status":"UNANSWERED"},{"item":"CURRENT_MEDS","status":"UNANSWERED"},
                {"item":"NEW_ITEM","status":"UNANSWERED"}],"completed_count":2,"next_unanswered":"SURGERY_ADMISSION"}
                """.trimIndent()

            val expected =
                mapOf(
                    QuestionnaireItem.DIAGNOSED_DISEASE to QuestionnaireItemStatus.COMPLETED,
                    QuestionnaireItem.DRUG_REACTION to QuestionnaireItemStatus.SKIPPED,
                    QuestionnaireItem.SURGERY_HOSPITALIZATION to QuestionnaireItemStatus.UNANSWERED,
                    QuestionnaireItem.CURRENT_MEDICATION to QuestionnaireItemStatus.UNANSWERED,
                )
            assertEquals(ApiResult.Success(expected), repository.getItemStatuses())
            assertEquals("/intake", lastRequest.url.encodedPath)
        }

    @Test
    fun diseaseNames_keepServerOrder() =
        runTest {
            assertEquals(ApiResult.Success(listOf("고혈압", "당뇨병")), repository.getDiseaseNames())
        }

    @Test
    fun diagnosedDiseases_areReadWithRecords() =
        runTest {
            body = DIAGNOSES

            val expected =
                listOf(
                    DiseaseRecord("고혈압", RecordPeriod.Year(2022), "예시의원", false, TreatmentStatus.IN_TREATMENT, id = "11"),
                    DiseaseRecord("당뇨병", id = "12"),
                )
            assertEquals(ApiResult.Success(RecordAnswer(PresenceAnswer.YES, expected)), repository.getDiagnosedDiseases())
        }

    @Test
    fun selectedDiseases_areSentAsCodeOrCustomNameOnly() =
        runTest {
            body = DIAGNOSES

            assertEquals(ApiResult.Success(Unit), repository.saveDiagnosedDiseases(PresenceAnswer.YES, listOf("고혈압", "가상병")))

            // 병명 목록을 조회한 적이 없으면 먼저 조회해 병 코드를 찾음
            assertEquals(listOf("/diseases", "/intake/diagnoses"), engine.requestHistory.map { it.url.encodedPath })
            assertEquals(HttpMethod.Put, lastRequest.method)
            // 병별 기록 칸을 보내면 앞서 적은 기록이 지워짐
            assertRequest("""{"answer":"YES","items":[{"disease_code":"HTN"},{"custom_name":"가상병"}]}""")
        }

    @Test
    fun noOrSkippedDisease_isSentWithoutItems() =
        runTest {
            body = """{"answer":"NO","items":[]}"""

            repository.saveDiagnosedDiseases(PresenceAnswer.NO, emptyList())
            assertRequest("""{"answer":"NO","items":[]}""")

            repository.saveDiagnosedDiseases(PresenceAnswer.SKIPPED, emptyList())
            assertRequest("""{"answer":"SKIPPED","items":[]}""")
            assertEquals(2, engine.requestHistory.size)
        }

    @Test
    fun diseaseRecords_sendClearedFieldsAsNull() =
        runTest {
            body = DIAGNOSES
            val records =
                listOf(
                    DiseaseRecord("고혈압", RecordPeriod.Year(2022), "예시의원", false, TreatmentStatus.NOT_TREATED, id = "11"),
                    DiseaseRecord("당뇨병", RecordPeriod.Unknown, null, true, TreatmentStatus.NOT_SURE, id = "12"),
                    DiseaseRecord("가상병", id = "13"),
                )

            assertEquals(ApiResult.Success(Unit), repository.saveDiseaseRecords(records))

            assertRequest(
                """
                {"answer":"YES","items":[
                {"id":11,"period":{"type":"YEAR","year":2022},"hospital_name":"예시의원","hospital_unknown":false,"treatment_status":"NOT_TREATING"},
                {"id":12,"period":{"type":"UNKNOWN"},"hospital_name":null,"hospital_unknown":true,"treatment_status":"UNKNOWN"},
                {"id":13,"period":null,"hospital_name":null,"hospital_unknown":false,"treatment_status":null}]}
                """.trimIndent(),
            )
        }

    @Test
    fun drugReactions_keepIdAndReturnSavedRecords() =
        runTest {
            body =
                """
                {"answer":"YES","items":[{"id":3,"drug_name":null,"symptom":"어지러움"},
                {"id":4,"drug_name":"CT 조영제","symptom":"가려움"}]}
                """.trimIndent()
            val answer =
                RecordAnswer(
                    PresenceAnswer.YES,
                    listOf(DrugReactionRecord(null, "어지러움", id = "3"), DrugReactionRecord("CT 조영제", "가려움")),
                )

            val saved = repository.saveDrugReactions(answer)

            assertEquals("/intake/drug-reactions", lastRequest.url.encodedPath)
            assertRequest(
                """
                {"answer":"YES","items":[{"id":3,"drug_name":null,"symptom":"어지러움"},{"drug_name":"CT 조영제","symptom":"가려움"}]}
                """.trimIndent(),
            )
            val expected = listOf(answer.records[0], answer.records[1].copy(id = "4"))
            assertEquals(ApiResult.Success(RecordAnswer(PresenceAnswer.YES, expected)), saved)
            assertEquals(saved, repository.getDrugReactions())
        }

    @Test
    fun surgeries_convertEveryPeriod() =
        runTest {
            val periods =
                mapOf(
                    """{"type":"YEAR","year":2024}""" to RecordPeriod.Year(2024),
                    """{"type":"WITHIN_5Y"}""" to RecordPeriod.WithinFiveYears,
                    """{"type":"Y5_TO_10"}""" to RecordPeriod.FiveToTenYears,
                    """{"type":"OVER_10Y"}""" to RecordPeriod.OverTenYears,
                    """{"type":"UNKNOWN"}""" to RecordPeriod.Unknown,
                    "null" to null,
                )

            periods.forEach { (json, period) ->
                body = """{"answer":"YES","items":[{"id":5,"name":"맹장 수술","period":$json}]}"""
                val answer = RecordAnswer(PresenceAnswer.YES, listOf(SurgeryRecord("맹장 수술", period, id = "5")))

                assertEquals(ApiResult.Success(answer), repository.getSurgeries())
                assertEquals(ApiResult.Success(answer), repository.saveSurgeries(answer))
                assertEquals("/intake/surgeries", lastRequest.url.encodedPath)
                assertRequest(body)
            }
        }

    @Test
    fun hospitalizationsAndMedicalDevices_areSentInServerFormat() =
        runTest {
            body =
                """{"answer":"YES","items":[{"id":8,"reason":"폐렴","period":{"type":"YEAR","year":2024},"hospital_name":"예시병원"}]}"""
            val hospitalizations =
                RecordAnswer(PresenceAnswer.YES, listOf(HospitalizationRecord("폐렴", RecordPeriod.Year(2024), "예시병원", id = "8")))
            assertEquals(ApiResult.Success(hospitalizations), repository.getHospitalizations())
            assertEquals(ApiResult.Success(hospitalizations), repository.saveHospitalizations(hospitalizations))
            assertEquals("/intake/admissions", lastRequest.url.encodedPath)
            assertRequest(body)

            body = """{"answer":"YES","items":[{"id":2,"device_type":"스텐트","period":{"type":"Y5_TO_10"},"note":null}]}"""
            val devices =
                RecordAnswer(PresenceAnswer.YES, listOf(MedicalDeviceRecord("스텐트", RecordPeriod.FiveToTenYears, null, id = "2")))
            assertEquals(ApiResult.Success(devices), repository.getMedicalDevices())
            assertEquals(ApiResult.Success(devices), repository.saveMedicalDevices(devices))
            assertEquals("/intake/implants", lastRequest.url.encodedPath)
            assertRequest(body)
        }

    @Test
    fun answerWithoutRecords_isUnansweredNoOrSkipped() =
        runTest {
            val answers =
                mapOf("null" to PresenceAnswer.UNANSWERED, "\"NO\"" to PresenceAnswer.NO, "\"SKIPPED\"" to PresenceAnswer.SKIPPED)

            answers.forEach { (json, presence) ->
                body = """{"answer":$json,"items":[]}"""
                assertEquals(
                    ApiResult.Success(RecordAnswer<DrugReactionRecord>(presence, emptyList())),
                    repository.getDrugReactions(),
                )
            }
        }

    @Test
    fun skippingAnsweredScreen_returnsRecordsServerKept() =
        runTest {
            body = """{"answer":"YES","items":[{"id":5,"name":"맹장 수술","period":null}]}"""

            val saved = repository.saveSurgeries(RecordAnswer(PresenceAnswer.SKIPPED, emptyList()))

            assertRequest("""{"answer":"SKIPPED","items":[]}""")
            assertEquals(PresenceAnswer.YES, saved.getOrNull()?.presence)
            assertEquals(listOf(SurgeryRecord("맹장 수술", null, id = "5")), saved.getOrNull()?.records)
        }

    @Test
    fun currentMedicationAnswer_readsUnknownAnswerAsUnanswered() =
        runTest {
            val answers =
                mapOf(
                    "\"YES\"" to PresenceAnswer.YES,
                    "\"NO\"" to PresenceAnswer.NO,
                    "\"SKIPPED\"" to PresenceAnswer.SKIPPED,
                    "\"DONT_KNOW\"" to PresenceAnswer.UNANSWERED,
                    "null" to PresenceAnswer.UNANSWERED,
                )

            answers.forEach { (json, presence) ->
                body = """{"answer":$json,"bundles":[{"id":1,"name":"가상 묶음"}]}"""
                assertEquals(ApiResult.Success(presence), repository.getCurrentMedicationAnswer())
            }
        }

    @Test
    fun currentMedicationAnswer_isSentWithoutDeletingBundles() =
        runTest {
            status = HttpStatusCode.NoContent

            assertEquals(ApiResult.Success(Unit), repository.saveCurrentMedicationAnswer(PresenceAnswer.YES))

            assertEquals(HttpMethod.Put, lastRequest.method)
            assertEquals("/intake/current-meds", lastRequest.url.encodedPath)
            assertRequest("""{"answer":"YES"}""")
            assertEquals(0, clearedCount)
        }

    @Test
    fun clearingMedications_isOneRequestAndNotifiesOnlyOnSuccess() =
        runTest {
            status = HttpStatusCode.InternalServerError
            assertIs<ApiResult.ServerError>(repository.clearCurrentMedications())
            assertEquals(0, clearedCount)

            status = HttpStatusCode.NoContent
            assertEquals(ApiResult.Success(Unit), repository.clearCurrentMedications())

            assertRequest("""{"answer":"NO","delete_registered_bundles":true}""")
            assertEquals(2, engine.requestHistory.size)
            assertEquals(1, clearedCount)
        }

    @Test
    fun recordsMissingOnServer_areSavedAgainAsNewOnes() =
        runTest {
            rejectsSavedIds = true
            val year = RecordPeriod.Year(2024)

            body = """{"answer":"YES","items":[{"id":9,"drug_name":null,"symptom":"어지러움"}]}"""
            val drugReactions = repository.saveDrugReactions(yes(DrugReactionRecord(null, "어지러움", id = "3")))
            assertEquals(yes(DrugReactionRecord(null, "어지러움", id = "9")), drugReactions.getOrNull())
            assertRequest("""{"answer":"YES","items":[{"drug_name":null,"symptom":"어지러움"}]}""")

            body = """{"answer":"YES","items":[{"id":9,"name":"맹장 수술","period":{"type":"YEAR","year":2024}}]}"""
            val surgeries = repository.saveSurgeries(yes(SurgeryRecord("맹장 수술", year, id = "3")))
            assertEquals(yes(SurgeryRecord("맹장 수술", year, id = "9")), surgeries.getOrNull())

            body = """{"answer":"YES","items":[{"id":9,"reason":"폐렴","period":null,"hospital_name":"예시병원"}]}"""
            val hospitalizations = repository.saveHospitalizations(yes(HospitalizationRecord("폐렴", null, "예시병원", id = "3")))
            assertEquals(yes(HospitalizationRecord("폐렴", null, "예시병원", id = "9")), hospitalizations.getOrNull())

            body = """{"answer":"YES","items":[{"id":9,"device_type":"스텐트","period":null,"note":null}]}"""
            val devices = repository.saveMedicalDevices(yes(MedicalDeviceRecord("스텐트", null, null, id = "3")))
            assertEquals(yes(MedicalDeviceRecord("스텐트", null, null, id = "9")), devices.getOrNull())

            assertEquals(8, engine.requestHistory.size)
        }

    @Test
    fun rejectedSave_isRetriedOnlyOnceAndOnlyWhenRecordIsMissing() =
        runTest {
            val answer = yes(DrugReactionRecord(null, "어지러움", id = "3"))

            status = HttpStatusCode.NotFound
            body = MISSING_RECORD
            assertEquals("NOT_FOUND", assertIs<ApiResult.ServerError>(repository.saveDrugReactions(answer)).error.code)
            assertEquals(2, engine.requestHistory.size)

            status = HttpStatusCode.BadRequest
            body = """{"code":"VALIDATION_FAILED","message":"입력 형식 오류"}"""
            assertEquals("VALIDATION_FAILED", assertIs<ApiResult.ServerError>(repository.saveDrugReactions(answer)).error.code)
            assertEquals(3, engine.requestHistory.size)
        }

    private fun <T> yes(record: T): RecordAnswer<T> = RecordAnswer(PresenceAnswer.YES, listOf(record))

    private suspend fun assertRequest(expected: String) {
        val sent: JsonElement = AppJson.parseToJsonElement(lastRequest.body.toByteArray().decodeToString())
        assertEquals(Json.parseToJsonElement(expected), sent)
    }

    private companion object {
        const val MISSING_RECORD = """{"code":"NOT_FOUND","message":"없거나 본인 기록이 아닌 항목 id"}"""
        const val DISEASES =
            """[{"code":"HTN","name":"고혈압","measurement_type":"BP"},{"code":"DM","name":"당뇨병","measurement_type":"GLUCOSE"}]"""
        const val DIAGNOSES =
            """{"answer":"YES","items":[{"id":11,"disease_code":"HTN","name":"고혈압","period":{"type":"YEAR","year":2022},
            "hospital_name":"예시의원","hospital_unknown":false,"treatment_status":"TREATING","complete":true},
            {"id":12,"disease_code":"DM","name":"당뇨병","period":null,"hospital_name":null,"hospital_unknown":false,
            "treatment_status":null,"complete":false}]}"""
    }
}
