package com.itdam.app.domain.rule

import com.itdam.app.core.time.AppTimeZone
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** 받은 때를 지금 기준으로 나타내는 방법, 글자는 화면에서 만듦 */
public sealed interface ElapsedTime {
    /** 1분이 지나지 않음 */
    public data object JustNow : ElapsedTime

    /** 1시간이 지나지 않음, 지난 분 */
    public data class Minutes(
        public val count: Int,
    ) : ElapsedTime

    /** 24시간이 지나지 않음, 지난 시간 */
    public data class Hours(
        public val count: Int,
    ) : ElapsedTime

    /** [MAX_ELAPSED_DAYS]일까지, 24시간을 하루로 센 날수 */
    public data class Days(
        public val count: Int,
    ) : ElapsedTime

    /** 그보다 오래되면 받은 날짜 */
    public data class OnDate(
        public val date: LocalDate,
    ) : ElapsedTime
}

/** 며칠 전으로 나타내는 가장 긴 날수 */
public const val MAX_ELAPSED_DAYS: Int = 7

/** [now]에서 본 [sentAt], 기기 시계가 늦어 앞날로 보이면 방금 받은 것으로 나타냄 */
public fun elapsedTimeOf(
    sentAt: Instant,
    now: Instant,
): ElapsedTime {
    val elapsed = now - sentAt
    return when {
        elapsed < 1.minutes -> ElapsedTime.JustNow
        elapsed < 1.hours -> ElapsedTime.Minutes(elapsed.inWholeMinutes.toInt())
        elapsed < 1.days -> ElapsedTime.Hours(elapsed.inWholeHours.toInt())
        elapsed.inWholeDays <= MAX_ELAPSED_DAYS -> ElapsedTime.Days(elapsed.inWholeDays.toInt())
        else -> ElapsedTime.OnDate(sentAt.toLocalDateTime(AppTimeZone).date)
    }
}
