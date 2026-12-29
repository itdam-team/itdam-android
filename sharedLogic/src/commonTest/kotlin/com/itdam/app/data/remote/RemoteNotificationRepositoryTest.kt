package com.itdam.app.data.remote

import com.itdam.app.core.config.AppConfig
import com.itdam.app.core.network.createHttpClient
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.NotificationKind
import com.itdam.app.domain.model.NotificationSettings
import com.itdam.app.domain.model.ReceivedNotification
import com.itdam.app.domain.model.ReceivedNotificationPage
import com.itdam.app.domain.rule.MedicationReminderTimes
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
import kotlin.time.Instant

/** 응답 본문은 서버 명세 0.3.1의 예시를 따르고 묶음 이름은 가상 이름 */
class RemoteNotificationRepositoryTest {
    private var response = HttpStatusCode.OK to "{}"
    private val engine = MockEngine { respond(response.second, response.first, headersOf(HttpHeaders.ContentType, "application/json")) }
    private val repository =
        RemoteNotificationRepository(
            client = createHttpClient(engine = engine, config = AppConfig(baseUrl = "https://example.invalid/", useMock = false)),
        )

    private val requests: List<String>
        get() = engine.requestHistory.map { "${it.method.value} ${it.url.fullPath}" }

    @Test
    fun settings_haveTogglesAndTimes() =
        runTest {
            response =
                HttpStatusCode.OK to
                """{"medication_enabled":true,"appointment_enabled":false,
                "medication_times":{"MORNING":"08:00","LUNCH":"12:30","DINNER":"18:30","BEDTIME":"22:00"}}"""

            // 홈의 시간대 규칙이 쓰는 시각과 서버의 시각이 같음
            val expected =
                NotificationSettings(isMedicationEnabled = true, isVisitEnabled = false, medicationTimes = MedicationReminderTimes)
            assertEquals(ApiResult.Success(expected), repository.getNotificationSettings())
            assertEquals(MedicationTimeSlot.entries.toSet() - MedicationTimeSlot.AS_NEEDED, expected.medicationTimes.keys)
        }

    @Test
    fun savingSettings_sendsBothToggles() =
        runTest {
            assertEquals(
                ApiResult.Success(Unit),
                repository.saveNotificationSettings(isMedicationEnabled = false, isVisitEnabled = true),
            )

            assertEquals(listOf("PUT /notification-settings"), requests)
            assertEquals(
                Json.parseToJsonElement("""{"medication_enabled":false,"appointment_enabled":true}"""),
                Json.parseToJsonElement(
                    engine.requestHistory
                        .last()
                        .body
                        .toByteArray()
                        .decodeToString(),
                ),
            )
        }

    @Test
    fun notifications_areReadWithNextCursor() =
        runTest {
            response =
                HttpStatusCode.OK to
                """{"items":[
                {"id":501,"type":"APPOINTMENT","title":"오늘은 예시내과 진료일입니다.","body":"본문","target_date":"2026-11-22",
                "sent_at":"2026-11-22T08:00:00+09:00"},
                {"id":498,"type":"MEDICATION","title":"아침 약 드실 시간이에요","body":"가상 묶음 챙겨 드세요.","target_date":null,
                "sent_at":"2026-11-21T08:00:00+09:00"}],"next_cursor":"498"}"""

            val visit =
                ReceivedNotification(
                    id = "501",
                    kind = NotificationKind.VISIT,
                    title = "오늘은 예시내과 진료일입니다.",
                    body = "본문",
                    targetDate = LocalDate(2026, 11, 22),
                    sentAt = Instant.parse("2026-11-21T23:00:00Z"),
                )
            val medication =
                ReceivedNotification(
                    id = "498",
                    kind = NotificationKind.MEDICATION,
                    title = "아침 약 드실 시간이에요",
                    body = "가상 묶음 챙겨 드세요.",
                    targetDate = null,
                    sentAt = Instant.parse("2026-11-20T23:00:00Z"),
                )
            assertEquals(
                ApiResult.Success(ReceivedNotificationPage(listOf(visit, medication), nextCursor = "498")),
                repository.getReceivedNotifications(kind = null, cursor = null),
            )
        }

    @Test
    fun kindAndCursor_areSentOnlyWhenGiven() =
        runTest {
            response = HttpStatusCode.OK to """{"items":[],"next_cursor":null}"""

            repository.getReceivedNotifications(kind = null, cursor = null)
            repository.getReceivedNotifications(kind = NotificationKind.VISIT, cursor = null)
            repository.getReceivedNotifications(kind = NotificationKind.MEDICATION, cursor = "498")

            assertEquals(
                listOf("GET /notifications", "GET /notifications?type=APPOINTMENT", "GET /notifications?type=MEDICATION&cursor=498"),
                requests,
            )
        }

    @Test
    fun hiddenKind_isLeftOutButCursorIsKept() =
        runTest {
            response =
                HttpStatusCode.OK to
                """{"items":[{"id":7,"type":"MEDICATION_NO_CHECK","title":"제목","body":"본문","target_date":"2026-11-21",
                "sent_at":"2026-11-21T21:00:00+09:00"}],"next_cursor":"7"}"""

            assertEquals(
                ReceivedNotificationPage(emptyList(), nextCursor = "7"),
                repository.getReceivedNotifications(kind = null, cursor = null).getOrNull(),
            )
        }

    @Test
    fun failure_isReported() =
        runTest {
            response = HttpStatusCode.InternalServerError to """{"code":"INTERNAL_ERROR","message":"확인용 실패"}"""
            assertIs<ApiResult.ServerError>(repository.getNotificationSettings())
            assertIs<ApiResult.ServerError>(repository.getReceivedNotifications(kind = null, cursor = null))
        }
}
