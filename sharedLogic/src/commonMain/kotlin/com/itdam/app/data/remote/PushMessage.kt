package com.itdam.app.data.remote

import com.itdam.app.domain.model.NotificationKind
import kotlinx.datetime.LocalDate

/**
 * 서버가 보낸 푸시에서 앱이 쓰는 값
 *
 * @param targetDate 복약 알림의 날짜, 담겨 오지 않았으면 null
 */
public data class PushMessage(
    public val kind: NotificationKind,
    public val targetDate: LocalDate?,
)

/**
 * 푸시에 담긴 [data]를 읽음, 값은 모두 글자로 옴
 * 앱이 모르는 종류이거나 이 앱의 푸시가 아니면 null
 */
public fun pushMessageOf(data: Map<String, String>): PushMessage? {
    val kind = data[TYPE_KEY]?.let(::notificationKindOf) ?: return null
    return PushMessage(kind = kind, targetDate = data[TARGET_DATE_KEY]?.let(LocalDate::parseOrNull))
}

private const val TYPE_KEY = "type"
private const val TARGET_DATE_KEY = "target_date"

private fun LocalDate.Companion.parseOrNull(text: String): LocalDate? = LocalDate.Formats.ISO.parseOrNull(text)
