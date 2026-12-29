package com.itdam.app.domain.model

import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/**
 * 06-04 받은 알림 하나, 묶음이나 병원 이름이 든 문구라 앱 안의 목록에서만 보여 줌
 *
 * @param targetDate 복약 알림이면 눌렀을 때 홈에서 고를 날짜, 그 밖은 null일 수 있음
 */
public data class ReceivedNotification(
    public val id: String,
    public val kind: NotificationKind,
    public val title: String,
    public val body: String,
    public val targetDate: LocalDate?,
    public val sentAt: Instant,
)

/**
 * 이어서 불러오는 받은 알림 한 묶음, 최근 순
 *
 * @param nextCursor 다음 묶음을 조회할 때 넘기는 값, 더 없으면 null
 */
public data class ReceivedNotificationPage(
    public val notifications: List<ReceivedNotification>,
    public val nextCursor: String?,
)

/** 받은 알림의 종류, 06-04의 탭으로 걸러 봄 */
public enum class NotificationKind {
    MEDICATION,
    VISIT,
}
