package com.itdam.app.data.fake

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.AppTimeZone
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.today
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.NotificationKind
import com.itdam.app.domain.model.NotificationSettings
import com.itdam.app.domain.model.ReceivedNotification
import com.itdam.app.domain.model.ReceivedNotificationPage
import com.itdam.app.domain.repository.NotificationRepository
import com.itdam.app.domain.rule.MedicationReminderTimes
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant

/**
 * 가짜 알림 저장소, 설정을 메모리에 들고 있고 받은 알림은 오늘 기준 가상 알림으로 만듦
 * 알림 시각은 화면정의서 06-03, 문구는 06-04 그림의 예시 값
 * 임시 - 알림 API 배포되면 실제 저장소로 교체
 */
public class FakeNotificationRepository(
    private val timeProvider: TimeProvider,
) : NotificationRepository,
    ResettableFakeData {
    private var settings = initialSettings

    override fun reset() {
        settings = initialSettings
    }

    override suspend fun getNotificationSettings(): ApiResult<NotificationSettings> = ApiResult.Success(settings)

    override suspend fun saveNotificationSettings(
        isMedicationEnabled: Boolean,
        isVisitEnabled: Boolean,
    ): ApiResult<Unit> {
        settings = settings.copy(isMedicationEnabled = isMedicationEnabled, isVisitEnabled = isVisitEnabled)
        return ApiResult.Success(Unit)
    }

    /** 지금 시각까지 받았을 알림만 최근 순으로, 가상 알림이 적어 한 번에 모두 돌려줌 */
    override suspend fun getReceivedNotifications(
        kind: NotificationKind?,
        cursor: String?,
    ): ApiResult<ReceivedNotificationPage> {
        val today = timeProvider.today()
        val medications =
            medicationSampleDays.flatMap { daysAgo ->
                val date = today.minus(daysAgo, DateTimeUnit.DAY)
                MedicationReminderTimes.map { (slot, time) -> medicationNotification(date, slot, time) }
            }
        val visits = visitSampleDays.map { daysAgo -> visitNotification(today.minus(daysAgo, DateTimeUnit.DAY)) }
        val received =
            (medications + visits)
                .filter { it.sentAt <= timeProvider.now() && (kind == null || it.kind == kind) }
                .sortedByDescending { it.sentAt }
        return ApiResult.Success(ReceivedNotificationPage(notifications = received, nextCursor = null))
    }

    private fun medicationNotification(
        date: LocalDate,
        slot: MedicationTimeSlot,
        time: LocalTime,
    ): ReceivedNotification =
        ReceivedNotification(
            id = "sample-medication-$date-$slot",
            kind = NotificationKind.MEDICATION,
            title = "${slotLabels.getValue(slot)} 약 드실 시간이에요",
            body = "식후 30분 감기약 챙겨 드세요.",
            targetDate = date,
            sentAt = date.atTime(time).toInstant(AppTimeZone),
        )

    private fun visitNotification(date: LocalDate): ReceivedNotification =
        ReceivedNotification(
            id = "sample-visit-$date",
            kind = NotificationKind.VISIT,
            title = "오늘은 예시내과 진료일입니다.",
            body = "홈에서 [진료 시작]을 누르고 건강 카드를 의사 선생님께 보여주세요.",
            targetDate = date,
            sentAt = date.atTime(visitTime).toInstant(AppTimeZone),
        )
}

private val visitTime = LocalTime(hour = 8, minute = 0)

private val initialSettings =
    NotificationSettings(isMedicationEnabled = true, isVisitEnabled = true, medicationTimes = MedicationReminderTimes)

private val slotLabels =
    mapOf(
        MedicationTimeSlot.MORNING to "아침",
        MedicationTimeSlot.LUNCH to "점심",
        MedicationTimeSlot.DINNER to "저녁",
        MedicationTimeSlot.BEDTIME to "취침 전",
    )

// 지난 시간 표기가 시간 · 며칠 전 · 날짜로 바뀌는 모습을 모두 볼 수 있는 날
private val medicationSampleDays = listOf(0, 1)
private val visitSampleDays = listOf(5, 19)
