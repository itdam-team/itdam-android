package com.itdam.app.domain.model

/** 01-11 연도 고르기 시트에서 고른 시기, 대략 시기를 연도로 바꾸지 않고 고른 그대로 둠 */
public sealed interface RecordPeriod {
    /** 목록에서 고른 연도 */
    public data class Year(
        public val year: Int,
    ) : RecordPeriod

    /** 최근 5년 안 */
    public data object WithinFiveYears : RecordPeriod

    /** 5~10년 전 */
    public data object FiveToTenYears : RecordPeriod

    /** 10년 지남 */
    public data object OverTenYears : RecordPeriod

    /** 시기 모름, 시트의 [기억이 안나요] */
    public data object Unknown : RecordPeriod
}
