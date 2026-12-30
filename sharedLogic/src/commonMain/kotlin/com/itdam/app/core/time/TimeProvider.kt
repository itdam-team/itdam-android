package com.itdam.app.core.time

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/** 앱 기준 시간대의 ID, 복약 시각·날짜 계산은 기기 시간대가 아닌 이 시간대 사용 */
public const val APP_TIME_ZONE_ID: String = "Asia/Seoul"

/** 앱 기준 시간대 */
public val AppTimeZone: TimeZone get() = TimeZone.of(APP_TIME_ZONE_ID)

/** 현재 시각 제공자, 시각이 필요한 코드는 시스템 시계를 직접 읽지 말고 이 인터페이스를 주입 */
public interface TimeProvider {
    public fun now(): Instant
}

/** 시스템 시계를 쓰는 기본 구현 */
public class SystemTimeProvider(
    private val clock: Clock = Clock.System,
) : TimeProvider {
    override fun now(): Instant = clock.now()
}

/** 테스트·미리보기용 고정 시각 구현 */
public class FixedTimeProvider(
    public var instant: Instant,
) : TimeProvider {
    override fun now(): Instant = instant
}

/** 앱 기준 시간대의 현재 날짜·시각 */
public fun TimeProvider.nowLocal(): LocalDateTime = now().toLocalDateTime(AppTimeZone)

/** 앱 기준 시간대의 오늘 날짜 */
public fun TimeProvider.today(): LocalDate = nowLocal().date
