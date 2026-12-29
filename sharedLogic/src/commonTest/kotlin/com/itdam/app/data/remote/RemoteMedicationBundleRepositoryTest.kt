package com.itdam.app.data.remote

import com.itdam.app.core.config.AppConfig
import com.itdam.app.core.network.AppJson
import com.itdam.app.core.network.createHttpClient
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.isNotFound
import com.itdam.app.domain.model.Medication
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationBundleInput
import com.itdam.app.domain.model.MedicationInput
import com.itdam.app.domain.model.MedicationStorage
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.MedicationTiming
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.encodedPath
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.io.IOException
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** 응답 본문은 서버 명세 0.3.1의 예시를 따르고 약 이름은 가상 이름으로 바꿈 */
class RemoteMedicationBundleRepositoryTest {
    // 차례로 돌려줄 응답, null이면 응답을 받지 못한 것으로 처리
    private val responses = ArrayDeque<Response?>()
    private val received = mutableListOf<HttpRequestData>()
    private val engine =
        MockEngine { request ->
            // 응답을 받지 못한 요청은 requestHistory에 남지 않아 받을 때 직접 적음
            received += request
            val response = responses.removeFirst() ?: throw IOException("연결 끊김")
            respond(response.body, response.status, headersOf(HttpHeaders.ContentType, "application/json"))
        }
    private val repository =
        RemoteMedicationBundleRepository(
            client = createHttpClient(engine = engine, config = AppConfig(baseUrl = "https://example.invalid/", useMock = false)),
        )

    private val lastRequest: HttpRequestData
        get() = received.last()

    private val requests: List<String>
        get() = received.map { "${it.method.value} ${it.url.encodedPath}" }

    @Test
    fun bundles_areReadInAppFormat() =
        runTest {
            respondWith("[$COLD_BUNDLE]")

            assertEquals(ApiResult.Success(listOf(coldBundle)), repository.getBundles())

            respondWith(COLD_BUNDLE)
            assertEquals(ApiResult.Success(coldBundle), repository.getBundle("7"))
            assertEquals(listOf("GET /med-bundles", "GET /med-bundles/7"), requests)
        }

    @Test
    fun everyTimeSlotTimingAndStorage_isConverted() =
        runTest {
            val timings = listOf("BEFORE", "WITH", "AFTER", "ANY")
            val slots = listOf("MORNING", "LUNCH", "DINNER", "BEDTIME")
            val medications =
                timings.mapIndexed { index, timing ->
                    val storage = if (index == 0) "ROOM_TEMP_LIGHT_PROTECTED" else "ROOM_TEMP"
                    """{"id":$index,"name":"가상약","dose_text":"1정","duration_days":null,"slots":["${slots[index]}"],
                    "meal_relation":"$timing","storage":"$storage","caution":null}"""
                }
            respondWith("""{"id":7,"name":"약","start_date":"2026-11-20","notify":true,"medications":$medications}""")
            val saved = assertIs<ApiResult.Success<MedicationBundle>>(repository.getBundle("7")).data

            assertEquals(MedicationTiming.entries.toList(), saved.medications.map { it.timing })
            assertEquals(MedicationTimeSlot.entries.dropLast(1), saved.medications.flatMap { it.timeSlots })
            assertEquals(MedicationStorage.ROOM_TEMPERATURE_LIGHT_PROTECTED, saved.medications.first().storage)
            assertEquals(MedicationStorage.ROOM_TEMPERATURE, saved.medications.last().storage)

            // 읽은 값을 그대로 저장하면 서버의 값으로 되돌아감
            respondWith(COLD_BUNDLE)
            repository.updateBundle("7", input(*saved.medications.map { it.toSavedInput() }.toTypedArray()))
            val body = lastBody()
            timings.forEachIndexed { index, timing ->
                assertTrue(""""slots":["${slots[index]}"],"meal_relation":"$timing"""" in body, body)
            }
        }

    @Test
    fun newBundle_isSentAsManualWithClearedFieldsAsNull() =
        runTest {
            respondWith(COLD_BUNDLE, HttpStatusCode.Created)
            val daily =
                MedicationInput(
                    name = "가상약X정",
                    dose = "1정",
                    // 고른 순서와 상관없이 아침부터 보냄
                    timeSlots = linkedSetOf(MedicationTimeSlot.DINNER, MedicationTimeSlot.MORNING),
                    timing = MedicationTiming.BEFORE_MEAL,
                    days = 7,
                )
            val asNeeded =
                MedicationInput(
                    name = "예시진통정",
                    dose = "1정",
                    timeSlots = setOf(MedicationTimeSlot.AS_NEEDED),
                    storage = MedicationStorage.ROOM_TEMPERATURE,
                    caution = "졸음이 올 수 있음",
                )

            assertEquals(ApiResult.Success(coldBundle), repository.createBundle(input(daily, asNeeded)))

            assertEquals(listOf("POST /med-bundles"), requests)
            assertRequest(
                """{"name":"감기약","start_date":"2026-11-20","notify":true,"source":"MANUAL","medications":[
                {"name":"가상약X정","dose_text":"1정","duration_days":7,"continuous":false,"slots":["MORNING","DINNER"],
                "meal_relation":"BEFORE","storage":null,"caution":null,"mfds_item_seq":null},
                {"name":"예시진통정","dose_text":"1정","duration_days":null,"continuous":true,"slots":["PRN"],
                "meal_relation":null,"storage":"ROOM_TEMP","caution":"졸음이 올 수 있음","mfds_item_seq":null}]}""",
            )
        }

    @Test
    fun editedBundle_keepsMedicationIdsWithoutSource() =
        runTest {
            respondWith(COLD_BUNDLE)

            repository.updateBundle("7", input(simpleMedication(id = "70"), simpleMedication(id = null)))

            assertEquals(listOf("PUT /med-bundles/7"), requests)
            assertRequest(
                """{"name":"감기약","start_date":"2026-11-20","notify":true,"medications":[
                {"id":70,"name":"가상약","dose_text":"1정","duration_days":null,"continuous":true,"slots":["MORNING"],
                "meal_relation":null,"storage":null,"caution":null,"mfds_item_seq":null},
                {"name":"가상약","dose_text":"1정","duration_days":null,"continuous":true,"slots":["MORNING"],
                "meal_relation":null,"storage":null,"caution":null,"mfds_item_seq":null}]}""",
            )
        }

    @Test
    fun editedMedication_isSavedAlone() =
        runTest {
            respondWith(COLD_MEDICATION)

            assertEquals(
                ApiResult.Success(coldBundle.medications.first()),
                repository.updateMedication("70", simpleMedication(id = "70")),
            )

            assertEquals(listOf("PUT /medications/70"), requests)
            assertRequest(
                """{"name":"가상약","dose_text":"1정","duration_days":null,"continuous":true,"slots":["MORNING"],
                "meal_relation":null,"storage":null,"caution":null,"mfds_item_seq":null}""",
            )
        }

    @Test
    fun chosenDrug_isSentByCodeWithoutImage() =
        runTest {
            respondWith(COLD_MEDICATION)

            val chosen = simpleMedication(id = "70").copy(drugCode = "200000000", imageUrl = "https://example.invalid/img/1")
            repository.updateMedication("70", chosen)

            assertRequest(
                """{"name":"가상약","dose_text":"1정","duration_days":null,"continuous":true,"slots":["MORNING"],
                "meal_relation":null,"storage":null,"caution":null,"mfds_item_seq":"200000000"}""",
            )
        }

    @Test
    fun medicationRemovedElsewhere_isSavedAgainAsNewOne() =
        runTest {
            respondWith(MISSING, HttpStatusCode.NotFound)
            respondWith(COLD_BUNDLE)
            respondWith(COLD_BUNDLE)

            val result = repository.updateBundle("7", input(simpleMedication(id = "70"), simpleMedication(id = "99")))

            assertEquals(ApiResult.Success(coldBundle), result)
            assertEquals(listOf("PUT /med-bundles/7", "GET /med-bundles/7", "PUT /med-bundles/7"), requests)
            // 서버에 있는 약은 id를 그대로 보내야 지난 기록과 이어짐
            val body = lastBody()
            assertTrue(""""id":70""" in body, body)
            assertTrue("99" !in body, body)
        }

    @Test
    fun bundleRemovedElsewhere_isReportedAsMissingWithoutSavingAgain() =
        runTest {
            repeat(2) { respondWith(MISSING, HttpStatusCode.NotFound) }

            assertTrue(repository.updateBundle("7", input(simpleMedication(id = "70"))).isNotFound)
            assertEquals(listOf("PUT /med-bundles/7", "GET /med-bundles/7"), requests)
        }

    @Test
    fun missingBundleCheckFailure_isNotReportedAsMissing() =
        runTest {
            respondWith(MISSING, HttpStatusCode.NotFound)
            loseResponse()

            assertIs<ApiResult.NetworkError>(repository.updateBundle("7", input(simpleMedication(id = "70"))))
        }

    @Test
    fun deletingMissingBundle_isTreatedAsDeleted() =
        runTest {
            respondWith("", HttpStatusCode.NoContent)
            assertEquals(ApiResult.Success(Unit), repository.deleteBundle("7"))
            assertEquals(listOf("DELETE /med-bundles/7"), requests)

            respondWith(MISSING, HttpStatusCode.NotFound)
            assertEquals(ApiResult.Success(Unit), repository.deleteBundle("7"))

            loseResponse()
            assertIs<ApiResult.NetworkError>(repository.deleteBundle("7"))
        }

    @Test
    fun registrationWithLostResponse_isFoundInList() =
        runTest {
            val input = input(*coldBundle.medications.map { it.toSavedInput().copy(id = null) }.toTypedArray())
            loseResponse()
            respondWith("[$COLD_BUNDLE,${COLD_BUNDLE.replace("\"id\":7,", "\"id\":8,")}]")

            // 내용이 같은 약봉투가 여러 개면 마지막에 등록한 것
            assertEquals(ApiResult.Success(coldBundle.copy(id = "8")), repository.createBundle(input))
            assertEquals(listOf("POST /med-bundles", "GET /med-bundles"), requests)

            // 서버가 사진을 찾지 못해 사진 없이 저장됐어도 같은 약봉투
            respondWith("", HttpStatusCode.GatewayTimeout)
            respondWith("[${COLD_BUNDLE.replace("\"https://example.invalid/img/1\"", "null")}]")
            assertEquals("7", assertIs<ApiResult.Success<MedicationBundle>>(repository.createBundle(input)).data.id)
        }

    @Test
    fun registrationWithLostResponse_failsWhenListHasNoSameBundle() =
        runTest {
            val input = input(*coldBundle.medications.map { it.toSavedInput().copy(id = null) }.toTypedArray())

            loseResponse()
            respondWith("[$COLD_BUNDLE]")
            assertIs<ApiResult.NetworkError>(repository.createBundle(input.copy(name = "다른 약")))

            repeat(2) { loseResponse() }
            assertIs<ApiResult.NetworkError>(repository.createBundle(input))
        }

    @Test
    fun asNeededOnlyRegistration_isFoundWithNotificationTurnedOff() =
        runTest {
            val asNeeded = MedicationInput(name = "예시진통정", dose = "1정", timeSlots = setOf(MedicationTimeSlot.AS_NEEDED))
            loseResponse()
            respondWith(
                """[{"id":9,"name":"감기약","start_date":"2026-11-20","notify":false,"medications":[
                {"id":90,"name":"예시진통정","dose_text":"1정","duration_days":null,"slots":["PRN"]}]}]""",
            )

            assertEquals("9", assertIs<ApiResult.Success<MedicationBundle>>(repository.createBundle(input(asNeeded))).data.id)
        }

    @Test
    fun rejectedRegistration_isNotLookedUp() =
        runTest {
            respondWith("""{"code":"VALIDATION_FAILED","message":"입력 형식 오류"}""", HttpStatusCode.BadRequest)

            assertIs<ApiResult.ServerError>(repository.createBundle(input(simpleMedication(id = null))))
            assertEquals(listOf("POST /med-bundles"), requests)
        }

    private fun respondWith(
        body: String,
        status: HttpStatusCode = HttpStatusCode.OK,
    ) {
        responses += Response(body, status)
    }

    private fun loseResponse() {
        responses += null
    }

    private fun input(vararg medications: MedicationInput) =
        MedicationBundleInput(
            name = "감기약",
            startDate = LocalDate(2026, 11, 20),
            isNotificationEnabled = true,
            medications = medications.toList(),
        )

    private fun simpleMedication(id: String?) =
        MedicationInput(name = "가상약", dose = "1정", timeSlots = setOf(MedicationTimeSlot.MORNING), id = id)

    private fun Medication.toSavedInput() =
        MedicationInput(
            name = name,
            dose = dose,
            timeSlots = timeSlots,
            timing = timing,
            days = days,
            storage = storage,
            caution = caution,
            drugCode = drugCode,
            imageUrl = imageUrl,
            id = id,
        )

    private suspend fun lastBody(): String = lastRequest.body.toByteArray().decodeToString()

    private suspend fun assertRequest(expected: String) {
        assertEquals(Json.parseToJsonElement(expected), AppJson.parseToJsonElement(lastBody()))
    }

    private data class Response(
        val body: String,
        val status: HttpStatusCode,
    )

    private companion object {
        const val MISSING = """{"code":"NOT_FOUND","message":"없거나 본인 기록이 아닌 묶음"}"""
        const val COLD_MEDICATION =
            """{"id":70,"name":"가상약X정","dose_text":"1정","daily_times":3,"duration_days":7,"continuous":false,
            "end_date":"2026-11-26","ended":false,"slots":["MORNING","LUNCH","DINNER"],"meal_relation":"BEFORE","storage":null,
            "caution":null,"is_prn":false,"mfds_item_seq":"200000000","image_url":"https://example.invalid/img/1"}"""
        const val COLD_BUNDLE =
            """{"id":7,"name":"감기약","start_date":"2026-11-20","notify":true,"source":"PHOTO","medication_count":2,"medications":[
            $COLD_MEDICATION,
            {"id":72,"name":"예시진통정","dose_text":"1정","daily_times":null,"duration_days":null,"continuous":true,"end_date":null,
            "ended":false,"slots":["PRN"],"meal_relation":null,"storage":"ROOM_TEMP","caution":null,"is_prn":true,"image_url":null}]}"""

        val coldBundle =
            MedicationBundle(
                id = "7",
                name = "감기약",
                startDate = LocalDate(2026, 11, 20),
                isNotificationEnabled = true,
                medications =
                    listOf(
                        Medication(
                            id = "70",
                            name = "가상약X정",
                            dose = "1정",
                            timeSlots = setOf(MedicationTimeSlot.MORNING, MedicationTimeSlot.LUNCH, MedicationTimeSlot.DINNER),
                            timing = MedicationTiming.BEFORE_MEAL,
                            days = 7,
                            drugCode = "200000000",
                            imageUrl = "https://example.invalid/img/1",
                        ),
                        Medication(
                            id = "72",
                            name = "예시진통정",
                            dose = "1정",
                            timeSlots = setOf(MedicationTimeSlot.AS_NEEDED),
                            storage = MedicationStorage.ROOM_TEMPERATURE,
                        ),
                    ),
            )
    }
}
