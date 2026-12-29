package com.itdam.app.data.remote

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.map
import com.itdam.app.core.result.safeApiCall
import com.itdam.app.domain.model.NotificationKind
import com.itdam.app.domain.model.NotificationSettings
import com.itdam.app.domain.model.ReceivedNotification
import com.itdam.app.domain.model.ReceivedNotificationPage
import com.itdam.app.domain.repository.NotificationRepository
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/** 서버에 알림 설정 저장 · 조회와 받은 알림 조회 */
internal class RemoteNotificationRepository(
    private val client: HttpClient,
) : NotificationRepository {
    override suspend fun getNotificationSettings(): ApiResult<NotificationSettings> =
        safeApiCall<NotificationSettingsResponse> { client.get(SETTINGS_PATH) }.map { it.toSettings() }

    override suspend fun saveNotificationSettings(
        isMedicationEnabled: Boolean,
        isVisitEnabled: Boolean,
    ): ApiResult<Unit> =
        safeApiCall<Unit> {
            client.put(SETTINGS_PATH) { setBody(NotificationSettingsRequest(isMedicationEnabled, isVisitEnabled)) }
        }

    override suspend fun getReceivedNotifications(
        kind: NotificationKind?,
        cursor: String?,
    ): ApiResult<ReceivedNotificationPage> =
        safeApiCall<NotificationPageResponse> {
            client.get(NOTIFICATIONS_PATH) {
                parameter("type", kind?.serverName)
                parameter("cursor", cursor)
            }
        }.map { it.toPage() }

    private companion object {
        const val SETTINGS_PATH = "notification-settings"
        const val NOTIFICATIONS_PATH = "notifications"
    }
}

/** 알림 설정 조회 응답, [medicationTimes]는 시간대 이름과 시각 */
@Serializable
internal data class NotificationSettingsResponse(
    @SerialName("medication_enabled") val isMedicationEnabled: Boolean,
    @SerialName("appointment_enabled") val isVisitEnabled: Boolean,
    @SerialName("medication_times") val medicationTimes: Map<SlotDto, LocalTime>,
) {
    fun toSettings(): NotificationSettings =
        NotificationSettings(
            isMedicationEnabled = isMedicationEnabled,
            isVisitEnabled = isVisitEnabled,
            medicationTimes = medicationTimes.entries.associate { (slot, time) -> slot.toTimeSlot() to time },
        )
}

@Serializable
internal data class NotificationSettingsRequest(
    @SerialName("medication_enabled") val isMedicationEnabled: Boolean,
    @SerialName("appointment_enabled") val isVisitEnabled: Boolean,
)

@Serializable
internal data class NotificationPageResponse(
    val items: List<NotificationResponse>,
    @SerialName("next_cursor") val nextCursor: String? = null,
) {
    fun toPage(): ReceivedNotificationPage =
        ReceivedNotificationPage(notifications = items.mapNotNull { it.toNotification() }, nextCursor = nextCursor)
}

/** 받은 알림 하나, 화면에 보이지 않는 종류가 섞여 와도 읽을 수 있도록 종류는 글자로 받음 */
@Serializable
internal data class NotificationResponse(
    val id: Long,
    val type: String,
    val title: String,
    val body: String,
    @SerialName("target_date") val targetDate: LocalDate? = null,
    @SerialName("sent_at") val sentAt: Instant,
) {
    /** 복약 체크가 없을 때의 알림처럼 보여 주지 않는 종류면 null */
    fun toNotification(): ReceivedNotification? {
        val kind = notificationKindOf(type) ?: return null
        return ReceivedNotification(
            id = id.toString(),
            kind = kind,
            title = title,
            body = body,
            targetDate = targetDate,
            sentAt = sentAt,
        )
    }
}

/** 서버의 알림 종류 이름, 푸시에 담겨 오는 종류와 같음 */
private val NotificationKind.serverName: String
    get() =
        when (this) {
            NotificationKind.MEDICATION -> "MEDICATION"
            NotificationKind.VISIT -> "APPOINTMENT"
        }

/** 앱이 보여 주는 알림 종류, 모르는 이름이면 null */
internal fun notificationKindOf(serverName: String): NotificationKind? =
    NotificationKind.entries.firstOrNull { it.serverName == serverName }
