package com.itdam.app.feature.questionnaire

import com.itdam.app.domain.model.RecordPeriod

/** 01-11에서 고른 시기를 칸과 기록 카드에 보여 줄 글, 대략 시기는 고른 그대로 표시 */
internal val RecordPeriod.displayText: String
    get() =
        when (this) {
            is RecordPeriod.Year -> yearText(year)
            RecordPeriod.WithinFiveYears -> "최근 5년 안"
            RecordPeriod.FiveToTenYears -> "5~10년 전"
            RecordPeriod.OverTenYears -> "10년 지남"
            RecordPeriod.Unknown -> "시기 모름"
        }

/** 연도 목록과 칸에 쓰는 "2024년" 형식 */
internal fun yearText(year: Int): String = "${year}년"
