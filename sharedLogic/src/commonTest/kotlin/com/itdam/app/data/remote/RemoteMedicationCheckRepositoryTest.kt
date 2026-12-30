package com.itdam.app.data.remote

import com.itdam.app.core.config.AppConfig
import com.itdam.app.core.network.AppJson
import com.itdam.app.core.network.createHttpClient
import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.DailyMedicationChecks
import com.itdam.app.domain.model.DailyMedicationProgress
import com.itdam.app.domain.model.MedicationCheckKey
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.MedicationTiming
import com.itdam.app.domain.model.ScheduledBundle
import com.itdam.app.domain.model.ScheduledMedication
import com.itdam.app.domain.model.TimeSlotMedications
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.fullPath
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** 응답 본문은 서버 명세 0.3.1의 예시를 따르고 약 이름은 가상 이름으로 바꿈 */
class RemoteMedicationCheckRepositoryTest {
    private var status = HttpStatusCode.OK
    private var body = DAY_DOSES
    private val engine =
        MockEngine { respond(body, status, headersOf(HttpHeaders.ContentType, "application/json")) }
    private val repository =
        RemoteMedicationCheckRepository(
            client = createHttpClient(engine = engine, config = AppConfig(baseUrl = "https://example.invalid/", useMock = false)),
        )
    private val date = LocalDate(2026, 11, 20)

    private val requests: List<String>
        get() = engine.requestHistory.map { "${it.method.value} ${it.url.fullPath}" }

    @Test
    fun dailyChecks_areReadWithAsNeededOnlyBundlesLast() =
        runTest {
            val expected =
                DailyMedicationChecks(
                    date = date,
                    timeSlots =
                        listOf(
                            TimeSlotMedications(
                                MedicationTimeSlot.MORNING,
                                listOf(
                                    ScheduledBundle(
                                        id = "7",
                                        name = "고혈압약",
                                        timings = listOf(MedicationTiming.AFTER_MEAL),
                                        medications =
                                            listOf(
                                                ScheduledMedication("70", "가상약X정", "1정", isAsNeeded = false, isChecked = true),
                                                ScheduledMedication("72", "예시해열정", "1정", isAsNeeded = true, isChecked = false),
                                            ),
                                    ),
                                ),
                            ),
                            TimeSlotMedications(
                                MedicationTimeSlot.AS_NEEDED,
                                listOf(
                                    ScheduledBundle(
                                        id = "9",
                                        name = "상비약",
                                        timings = emptyList(),
                                        medications =
                                            listOf(
                                                ScheduledMedication("90", "예시진통정", "1정", isAsNeeded = true, isChecked = false),
                                            ),
                                    ),
                                ),
                            ),
                        ),
                    progress = DailyMedicationProgress(date, plannedCount = 4, checkedCount = 1),
                    hasRegisteredMedication = true,
                )

            assertEquals(ApiResult.Success(expected), repository.getDailyChecks(date))
            assertEquals(listOf("GET /doses?date=2026-11-20"), requests)
        }

    @Test
    fun dayWithoutMedication_hasNoTimeSlots() =
        runTest {
            body =
                """{"date":"2026-11-20","progress":{"date":"2026-11-20","due_count":0,"checked_count":0,"has_appointment":false,
                "is_future":false},"editable":true,"has_any_medication":true,"slots":[],"prn_only_bundles":[]}"""

            val checks = assertIs<ApiResult.Success<DailyMedicationChecks>>(repository.getDailyChecks(date)).data

            assertEquals(emptyList(), checks.timeSlots)
            assertEquals(true, checks.hasRegisteredMedication)
        }

    @Test
    fun progress_isReadForWholeRange() =
        runTest {
            body =
                """{"days":[{"date":"2026-11-20","due_count":4,"checked_count":1,"has_appointment":false,"is_future":false},
                {"date":"2026-11-21","due_count":2,"checked_count":0,"has_appointment":true,"is_future":true}]}"""

            assertEquals(
                ApiResult.Success(
                    listOf(
                        DailyMedicationProgress(date, plannedCount = 4, checkedCount = 1),
                        DailyMedicationProgress(LocalDate(2026, 11, 21), plannedCount = 2, checkedCount = 0),
                    ),
                ),
                repository.getProgress(date, LocalDate(2026, 11, 21)),
            )
            assertEquals(listOf("GET /doses/progress?from=2026-11-20&to=2026-11-21"), requests)
        }

    @Test
    fun oneMedication_isSavedAlone() =
        runTest {
            val result = repository.setChecked(date, listOf(key(MedicationTimeSlot.MORNING, "7", "70")), checked = false)

            // 저장한 뒤의 하루를 응답에서 읽어 다시 조회하지 않음
            assertEquals(date, assertIs<ApiResult.Success<DailyMedicationChecks>>(result).data.date)
            assertEquals(listOf("PUT /doses/checks"), requests)
            assertBodies("""{"date":"2026-11-20","scope":"MEDICATION","slot":"MORNING","medication_id":70,"checked":false}""")
        }

    @Test
    fun wholeBundle_isSavedOnceWithAsNeededMedications() =
        runTest {
            val keys =
                listOf(
                    key(MedicationTimeSlot.DINNER, "7", "70"),
                    key(MedicationTimeSlot.DINNER, "7", "71"),
                    key(MedicationTimeSlot.AS_NEEDED, "7", "72"),
                )

            repository.setChecked(date, keys, checked = true)

            assertBodies(
                """{"date":"2026-11-20","scope":"BUNDLE","slot":"DINNER","bundle_id":7,"checked":true,"prn_medication_ids":[72]}""",
            )
        }

    @Test
    fun severalBundles_areSavedOneByOne() =
        runTest {
            val keys = listOf(key(MedicationTimeSlot.LUNCH, "7", "70"), key(MedicationTimeSlot.LUNCH, "8", "80"))

            repository.setChecked(date, keys, checked = true)

            assertBodies(
                """{"date":"2026-11-20","scope":"MEDICATION","slot":"LUNCH","medication_id":70,"checked":true}""",
                """{"date":"2026-11-20","scope":"MEDICATION","slot":"LUNCH","medication_id":80,"checked":true}""",
            )
        }

    @Test
    fun asNeededOnly_isSavedWithoutTimeSlot() =
        runTest {
            val keys = listOf(key(MedicationTimeSlot.AS_NEEDED, "9", "90"), key(MedicationTimeSlot.AS_NEEDED, "9", "91"))

            repository.setChecked(date, keys, checked = true)

            assertBodies(
                """{"date":"2026-11-20","scope":"MEDICATION","medication_id":90,"checked":true,"prn_medication_ids":[91]}""",
            )
        }

    @Test
    fun rejectedCheck_stopsRemainingRequests() =
        runTest {
            status = HttpStatusCode.Conflict
            body = """{"code":"MEDICATION_NOT_DUE","message":"그 날짜 · 시간대에 먹지 않는 약"}"""
            val keys = listOf(key(MedicationTimeSlot.LUNCH, "7", "70"), key(MedicationTimeSlot.LUNCH, "8", "80"))

            val result = repository.setChecked(date, keys, checked = true)

            assertEquals("MEDICATION_NOT_DUE", assertIs<ApiResult.ServerError>(result).error.code)
            assertEquals(1, requests.size)
        }

    private fun key(
        timeSlot: MedicationTimeSlot,
        bundleId: String,
        medicationId: String,
    ) = MedicationCheckKey(timeSlot, bundleId, medicationId)

    private suspend fun assertBodies(vararg expected: String) {
        assertEquals(
            expected.map { Json.parseToJsonElement(it) },
            engine.requestHistory.map { AppJson.parseToJsonElement(it.body.toByteArray().decodeToString()) },
        )
    }

    private companion object {
        const val DAY_DOSES =
            """{"date":"2026-11-20","editable":true,
            "progress":{"date":"2026-11-20","due_count":4,"checked_count":1,"has_appointment":false,"is_future":false},
            "slots":[{"slot":"MORNING","checked":true,"bundles":[{"bundle_id":7,"name":"고혈압약","meal_relations":["AFTER"],
            "checked":true,"has_prn":true,"medications":[
            {"medication_id":70,"name":"가상약X정","dose_text":"1정","is_prn":false,"checked":true},
            {"medication_id":72,"name":"예시해열정","dose_text":"1정","is_prn":true,"checked":false}]}]}],
            "prn_only_bundles":[{"bundle_id":9,"name":"상비약","meal_relations":[],"checked":false,"has_prn":true,"medications":[
            {"medication_id":90,"name":"예시진통정","dose_text":"1정","is_prn":true,"checked":false}]}],"has_any_medication":true}"""
    }
}
