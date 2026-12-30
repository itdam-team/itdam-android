package com.itdam.app.data.remote

import com.itdam.app.core.config.AppConfig
import com.itdam.app.core.network.AppJson
import com.itdam.app.core.network.createHttpClient
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.result.isNotFound
import com.itdam.app.core.time.FixedTimeProvider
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
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.fullPath
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** 응답 본문은 서버 명세 0.3.1의 예시를 따름 */
class RemoteVisitRepositoryTest {
    // 경로마다 돌려줄 응답, 없는 경로는 빈 성공 응답
    private val responses = mutableMapOf<String, Pair<HttpStatusCode, String>>()
    private val requests = mutableListOf<Pair<String, String>>()
    private val engine =
        MockEngine { request ->
            val key = "${request.method.value} ${request.url.fullPath}"
            if (request.method != HttpMethod.Get) requests += key to request.body.toByteArray().decodeToString()
            val (status, body) = responses[key] ?: (HttpStatusCode.OK to "{}")
            respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
        }
    private val repository =
        RemoteVisitRepository(
            client = createHttpClient(engine = engine, config = AppConfig(baseUrl = "https://example.invalid/", useMock = false)),
            timeProvider = FixedTimeProvider(Instant.parse("2026-11-22T04:50:00Z")),
        )

    @Test
    fun cards_areReadFromBothListsInDateOrder() =
        runTest {
            answer("GET /appointments?scope=upcoming", "[${card(31, "2026-11-22", "\"14:00\"", "TODAY")}]")
            answer(
                "GET /appointments?scope=past",
                "[${card(28, "2026-10-25", "null", "SUMMARIZED", hasSummary = true)},${card(20, "2026-09-27", "null", "PAST_NO_SUMMARY")}]",
            )

            val today = VisitCard("31", LocalDate(2026, 11, 22), LocalTime(14, 0), "예시내과", VisitCardStatus.VISIT_DAY)
            assertEquals(ApiResult.Success(listOf(today)), repository.getUpcomingVisitCards())
            assertEquals(
                listOf(
                    VisitCard("20", LocalDate(2026, 9, 27), null, "예시내과", VisitCardStatus.COMPLETED),
                    VisitCard("28", LocalDate(2026, 10, 25), null, "예시내과", VisitCardStatus.COMPLETED, hasSummary = true),
                    today,
                ),
                repository.getAllVisitCards().getOrNull(),
            )
        }

    @Test
    fun allCards_failWhenEitherListFails() =
        runTest {
            answer("GET /appointments?scope=upcoming", "[]")
            answer("GET /appointments?scope=past", ERROR, HttpStatusCode.InternalServerError)
            assertIs<ApiResult.ServerError>(repository.getAllVisitCards())
        }

    @Test
    fun visitDays_comeFromDailyProgress() =
        runTest {
            answer(
                "GET /doses/progress?from=2026-11-20&to=2026-11-22",
                """{"days":[{"date":"2026-11-20","due_count":4,"checked_count":1,"has_appointment":false,"is_future":false},
                {"date":"2026-11-22","due_count":2,"checked_count":0,"has_appointment":true,"is_future":true}]}""",
            )

            assertEquals(
                ApiResult.Success(setOf(LocalDate(2026, 11, 22))),
                repository.getVisitDays(LocalDate(2026, 11, 20), LocalDate(2026, 11, 22)),
            )
        }

    @Test
    fun schedule_isReadAndSavedInServerFormat() =
        runTest {
            answer("GET /appointments/31", visit(disease = "\"OTHER\"", customDisease = "\"가상병\"", prepNote = "\"공복\""))
            val saved = VisitSchedule("예시내과", LocalDate(2026, 11, 22), LocalTime(14, 0), VisitDisease.OTHER, "가상병", "공복")
            assertEquals(ApiResult.Success(saved), repository.getVisitSchedule("31"))

            answer("POST /appointments", visit(id = 40), HttpStatusCode.Created)
            assertEquals(ApiResult.Success("40"), repository.createVisitSchedule(saved))
            // 비운 칸은 null로 보내 앞의 값을 지움
            repository.updateVisitSchedule("31", VisitSchedule(" 예시안과 ", LocalDate(2026, 12, 6), disease = VisitDisease.DIABETES))

            assertRequests(
                "POST /appointments" to
                    """{"kind":"VISIT","hospital_text":"예시내과","appt_date":"2026-11-22","appt_time":"14:00","disease_choice":"OTHER",
                    "custom_disease_name":"가상병","prep_note":"공복"}""",
                "PUT /appointments/31" to
                    """{"kind":"VISIT","hospital_text":"예시안과","appt_date":"2026-12-06","appt_time":null,"disease_choice":"DM",
                    "custom_disease_name":null,"prep_note":null}""",
            )
        }

    @Test
    fun deletingMissingVisit_isTreatedAsDeleted() =
        runTest {
            answer("DELETE /appointments/31", MISSING, HttpStatusCode.NotFound)
            assertEquals(ApiResult.Success(Unit), repository.deleteVisitSchedule("31"))

            answer("PUT /appointments/31", MISSING, HttpStatusCode.NotFound)
            assertTrue(repository.updateVisitSchedule("31", VisitSchedule("예시내과", LocalDate(2026, 12, 6))).isNotFound)
        }

    @Test
    fun memoItems_keepFirstWrittenTime() =
        runTest {
            answer(
                "GET /appointments/31",
                visit(
                    memo =
                        """{"questions":["질문 하나","질문 둘"],
                        "memo":[{"text":"메모 하나","written_at":"2026-11-20T16:32:00+09:00"}]}""",
                ),
            )

            val memo = repository.getVisitMemo("31").getOrNull()!!
            val note = VisitMemoNote("메모 하나", writtenAt = LocalDateTime(2026, 11, 20, 16, 32))
            assertEquals(VisitMemo(listOf("질문 하나", "질문 둘"), listOf(note)), memo)

            // 고친 메모는 처음 적은 시각 그대로, 새 메모는 서버가 시각을 채우도록 보내지 않음, 모두 지우면 빈 목록을 보냄
            val edited = listOf(note.copy(text = "고친 메모"), VisitMemoNote("새 메모"))
            repository.saveVisitMemo("31", VisitMemo(questions = listOf("질문 둘", " "), notes = edited))
            repository.saveVisitMemo("31", VisitMemo())
            assertRequests(
                "PUT /appointments/31/memo" to
                    """{"questions":["질문 둘"],
                    "memo":[{"text":"고친 메모","written_at":"2026-11-20T07:32:00Z"},{"text":"새 메모"}]}""",
                "PUT /appointments/31/memo" to """{"questions":[],"memo":[]}""",
            )
        }

    @Test
    fun onlyChangedVitals_areSaved() =
        runTest {
            answer("GET /appointments/31", visit(disease = "\"HTN\"", vitals = BLOOD_PRESSURE))
            val saved = repository.getVisitMemo("31").getOrNull()!!
            assertEquals(BloodPressure(128, 78), saved.bloodPressure)

            // 그대로 저장하면 잰 시각이 바뀌지 않도록 보내지 않음
            repository.saveVisitMemo("31", saved)
            repository.saveVisitMemo("31", saved.copy(bloodPressure = BloodPressure(130, 80)))
            // 앞에서 저장한 값과 견줘, 처음 값으로 되돌려도 다시 보냄
            repository.saveVisitMemo("31", saved)

            assertRequests(
                "PUT /appointments/31/memo" to EMPTY_MEMO,
                "PUT /appointments/31/vitals/bp" to """{"systolic":130,"diastolic":80,"measured_at":"2026-11-22T04:50:00Z"}""",
                "PUT /appointments/31/memo" to EMPTY_MEMO,
                "PUT /appointments/31/vitals/bp" to """{"systolic":128,"diastolic":78,"measured_at":"2026-11-22T04:50:00Z"}""",
                "PUT /appointments/31/memo" to EMPTY_MEMO,
            )
        }

    @Test
    fun bloodSugar_canBeCleared() =
        runTest {
            answer(
                "GET /appointments/31",
                visit(disease = "\"DM\"", vitals = """{"bp":null,"glucose":{"glucose":110,"context":"FASTING"}}"""),
            )
            val saved = repository.getVisitMemo("31").getOrNull()!!
            assertEquals(BloodSugar(110, BloodSugarTiming.FASTING), saved.bloodSugar)

            repository.saveVisitMemo("31", saved.copy(bloodSugar = null))

            assertRequests(
                "PUT /appointments/31/vitals/glucose" to """{"glucose":null,"context":null}""",
                "PUT /appointments/31/memo" to EMPTY_MEMO,
            )
        }

    @Test
    fun failedVitals_stopBeforeSavingTheRest() =
        runTest {
            answerEmptyVisit()
            answer("PUT /appointments/31/vitals/bp", ERROR, HttpStatusCode.InternalServerError)

            assertIs<ApiResult.ServerError>(repository.saveVisitMemo("31", VisitMemo(bloodPressure = BloodPressure(130, 80))))
            assertIs<ApiResult.ServerError>(repository.saveVisitSummary("31", VisitSummary(bloodPressure = BloodPressure(130, 80))))

            assertEquals(List(2) { "PUT /appointments/31/vitals/bp" }, requests.map { it.first })
        }

    @Test
    fun revertedVitalsAfterLostResponse_areSentAgain() =
        runTest {
            answer("GET /appointments/31", visit(disease = "\"HTN\"", vitals = BLOOD_PRESSURE))
            val pressure = repository.getVisitMemo("31").getOrNull()!!
            // 서버는 130/80을 저장했지만 응답을 받지 못함
            answer("PUT /appointments/31/vitals/bp", ERROR, HttpStatusCode.GatewayTimeout)
            assertIs<ApiResult.ServerError>(repository.saveVisitMemo("31", pressure.copy(bloodPressure = BloodPressure(130, 80))))
            answer("GET /appointments/31", visit(disease = "\"HTN\"", vitals = BLOOD_PRESSURE.replace("128", "130").replace("78", "80")))
            answer("PUT /appointments/31/vitals/bp", "{}")
            assertEquals(ApiResult.Success(Unit), repository.saveVisitMemo("31", pressure))

            answer("GET /appointments/31", visit(disease = "\"DM\""))
            val sugar = repository.getVisitMemo("31").getOrNull()!!
            answer("PUT /appointments/31/vitals/glucose", ERROR, HttpStatusCode.GatewayTimeout)
            repository.saveVisitMemo("31", sugar.copy(bloodSugar = BloodSugar(110)))
            answer("GET /appointments/31", visit(disease = "\"DM\"", vitals = """{"bp":null,"glucose":{"glucose":110,"context":null}}"""))
            answer("PUT /appointments/31/vitals/glucose", "{}")
            assertEquals(ApiResult.Success(Unit), repository.saveVisitMemo("31", sugar))

            assertRequests(
                "PUT /appointments/31/vitals/bp" to """{"systolic":130,"diastolic":80,"measured_at":"2026-11-22T04:50:00Z"}""",
                "PUT /appointments/31/vitals/bp" to """{"systolic":128,"diastolic":78,"measured_at":"2026-11-22T04:50:00Z"}""",
                "PUT /appointments/31/memo" to EMPTY_MEMO,
                "PUT /appointments/31/vitals/glucose" to """{"glucose":110,"context":null}""",
                "PUT /appointments/31/vitals/glucose" to """{"glucose":null,"context":null}""",
                "PUT /appointments/31/memo" to EMPTY_MEMO,
            )
        }

    @Test
    fun clearingStoredBloodPressure_isNotTreatedAsSaved() =
        runTest {
            answerEmptyVisit()
            val empty = repository.getVisitMemo("31").getOrNull()!!
            // 혈압만 저장되고 질문 · 메모는 실패
            answer("PUT /appointments/31/memo", ERROR, HttpStatusCode.InternalServerError)
            repository.saveVisitMemo("31", empty.copy(bloodPressure = BloodPressure(130, 80)))
            answer("PUT /appointments/31/memo", "{}")

            assertIs<ApiResult.UnknownError>(repository.saveVisitMemo("31", empty))
        }

    @Test
    fun summary_isFilledWithCurrentNextVisit() =
        runTest {
            answer("GET /appointments/31", visit(vitals = BLOOD_PRESSURE, summary = SUMMARY))
            // 일정 화면에서 고친 준비할 것
            answer("GET /appointments/40", visit(id = 40, prepNote = "\"고친 준비사항\""))

            assertEquals(
                VisitSummary(
                    bloodPressure = BloodPressure(128, 78),
                    heardExplanation = "용량 그대로",
                    medicationChange = MedicationChange.SAME,
                    nextVisit = NextVisitAnswer.SCHEDULED,
                    nextVisitDate = LocalDate(2027, 2, 22),
                    nextVisitTime = LocalTime(10, 30),
                    nextVisitPrepNote = "고친 준비사항",
                    savedAt = LocalDateTime(2026, 11, 22, 15, 10),
                ),
                repository.getVisitSummary("31").getOrNull(),
            )
        }

    @Test
    fun summaryWithDeletedNextVisit_hasNoNextVisitDate() =
        runTest {
            // 지운 다음 진료는 날짜 · 시각 · 진료가 모두 null로 옴
            answer(
                "GET /appointments/31",
                visit(
                    summary =
                        """{"heard_explanation":"용량 그대로","med_change":"SAME","next_appt_known":"KNOWN","next_appt_date":null,
                        "next_appt_time":null,"todo_note":"공복","next_appointment":null,"saved_at":"2026-11-22T15:10:00+09:00"}""",
                ),
            )
            assertDeletedNextVisit(repository.getVisitSummary("31").getOrNull()!!)

            // 요약을 읽은 뒤 다음 진료를 읽기 전에 지운 경우
            answer("GET /appointments/31", visit(summary = SUMMARY))
            answer("GET /appointments/40", MISSING, HttpStatusCode.NotFound)
            assertDeletedNextVisit(repository.getVisitSummary("31").getOrNull()!!)
        }

    private fun assertDeletedNextVisit(summary: VisitSummary) {
        assertEquals(NextVisitAnswer.SCHEDULED, summary.nextVisit)
        assertNull(summary.nextVisitDate)
        assertNull(summary.nextVisitTime)
        assertEquals("용량 그대로", summary.heardExplanation)
    }

    @Test
    fun summaryWithoutNextVisit_isNotUnanswered() =
        runTest {
            // [있어요]로 만든 다음 진료는 [없어요]로 바꿔 저장해도 서버에 남아 함께 옴
            answer("GET /appointments/31", visit(summary = SUMMARY.replace("KNOWN", "NONE")))
            // 쓰지 않는 다음 진료는 읽지 않으므로, 읽을 수 없어도 요약을 엶
            answer("GET /appointments/40", ERROR, HttpStatusCode.InternalServerError)
            val answered = repository.getVisitSummary("31").getOrNull()!!
            assertEquals(NextVisitAnswer.NONE, answered.nextVisit)
            assertNull(answered.nextVisitDate)
            assertNull(answered.nextVisitPrepNote)

            answer("GET /appointments/31", visit(summary = SUMMARY.replace("\"KNOWN\"", "null")))
            assertNull(repository.getVisitSummary("31").getOrNull()!!.nextVisit)
        }

    @Test
    fun summary_failsWhenNextVisitCannotBeRead() =
        runTest {
            answer("GET /appointments/31", visit(summary = SUMMARY))
            answer("GET /appointments/40", ERROR, HttpStatusCode.InternalServerError)
            assertIs<ApiResult.ServerError>(repository.getVisitSummary("31"))
        }

    @Test
    fun summaryBeforeSaving_hasOnlyVitals() =
        runTest {
            answer("GET /appointments/31", visit(vitals = BLOOD_PRESSURE))
            assertEquals(ApiResult.Success(VisitSummary(bloodPressure = BloodPressure(128, 78))), repository.getVisitSummary("31"))
        }

    @Test
    fun nextVisitAnswers_areSavedInServerValues() =
        runTest {
            answerEmptyVisit()
            repository.saveVisitSummary(
                "31",
                VisitSummary(
                    heardExplanation = "설명",
                    medicationChange = MedicationChange.CHANGED,
                    nextVisit = NextVisitAnswer.SCHEDULED,
                    nextVisitDate = LocalDate(2027, 2, 22),
                    nextVisitTime = LocalTime(10, 30),
                    nextVisitPrepNote = "공복",
                ),
            )
            repository.saveVisitSummary("31", VisitSummary(nextVisit = NextVisitAnswer.UNDECIDED))
            repository.saveVisitSummary("31", VisitSummary(nextVisit = NextVisitAnswer.NONE))
            repository.saveVisitSummary("31", VisitSummary())

            fun empty(known: String) =
                """{"heard_explanation":null,"med_change":null,"next_appt_known":$known,"next_appt_date":null,"next_appt_time":null,
                "todo_note":null}"""
            assertRequests(
                "PUT /appointments/31/summary" to
                    """{"heard_explanation":"설명","med_change":"CHANGED","next_appt_known":"KNOWN","next_appt_date":"2027-02-22",
                    "next_appt_time":"10:30","todo_note":"공복"}""",
                "PUT /appointments/31/summary" to empty("\"UNKNOWN\""),
                "PUT /appointments/31/summary" to empty("\"NONE\""),
                "PUT /appointments/31/summary" to empty("null"),
            )
        }

    @Test
    fun startingVisit_postsWithoutBody() =
        runTest {
            assertEquals(ApiResult.Success(Unit), repository.startVisit("31"))
            assertEquals(listOf("POST /appointments/31/start"), requests.map { it.first })
        }

    /** 수치를 저장할 때 먼저 읽는 진료, 저장한 수치 없음 */
    private fun answerEmptyVisit() = answer("GET /appointments/31", visit())

    private fun answer(
        request: String,
        body: String,
        status: HttpStatusCode = HttpStatusCode.OK,
    ) {
        responses[request] = status to body
    }

    private fun assertRequests(vararg expected: Pair<String, String>) {
        assertEquals(
            expected.map { (request, body) -> request to Json.parseToJsonElement(body) },
            requests.map { (request, body) -> request to AppJson.parseToJsonElement(body) },
        )
    }

    private fun card(
        id: Int,
        date: String,
        time: String,
        state: String,
        hasSummary: Boolean = false,
    ) = """{"id":$id,"kind":"VISIT","hospital_text":"예시내과","appt_date":"$date","appt_time":$time,"days_left":0,"state":"$state",
        "has_summary":$hasSummary}"""

    private fun visit(
        id: Int = 31,
        disease: String = "null",
        customDisease: String = "null",
        prepNote: String = "null",
        memo: String = EMPTY_MEMO,
        vitals: String = """{"bp":null,"glucose":null}""",
        summary: String = "null",
    ) = """{"id":$id,"kind":"VISIT","hospital_text":"예시내과","appt_date":"2026-11-22","appt_time":"14:00","days_left":0,"state":"STARTED",
        "has_summary":false,"disease_choice":$disease,"custom_disease_name":$customDisease,"measurement_type":null,"prep_note":$prepNote,
        "started_at":"2026-11-22T13:40:00+09:00","memo":$memo,"vitals":$vitals,"summary":$summary}"""

    private companion object {
        const val EMPTY_MEMO = """{"questions":[],"memo":[]}"""
        const val ERROR = """{"code":"INTERNAL_ERROR","message":"확인용 실패"}"""
        const val MISSING = """{"code":"NOT_FOUND","message":"없거나 본인 기록이 아닌 진료"}"""
        const val BLOOD_PRESSURE = """{"bp":{"systolic":128,"diastolic":78,"measured_at":"2026-11-22T13:50:00+09:00"},"glucose":null}"""
        const val SUMMARY =
            """{"heard_explanation":"용량 그대로","med_change":"SAME","next_appt_known":"KNOWN","next_appt_date":"2027-02-22",
            "next_appt_time":"10:30","todo_note":"요약에 저장한 준비사항",
            "next_appointment":{"id":40,"appt_date":"2027-02-22","appt_time":"10:30"},"saved_at":"2026-11-22T15:10:00+09:00"}"""
    }
}
