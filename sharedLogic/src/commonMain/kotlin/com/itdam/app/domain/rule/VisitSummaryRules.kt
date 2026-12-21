package com.itdam.app.domain.rule

import com.itdam.app.domain.model.NextVisitAnswer
import com.itdam.app.domain.model.VisitSchedule
import com.itdam.app.domain.model.VisitSummary
import kotlinx.datetime.LocalDate

/**
 * 03-09 진료 요약 칸의 최대 글자 수
 * 임시 - 진료 요약 API 배포되면 교체, 지금 값은 API 명세 v0.3.1 `VisitSummaryInput`
 */
public object VisitSummaryLimits {
    /** 들은 설명 */
    public const val HEARD_EXPLANATION_MAX_LENGTH: Int = 2000

    /** 검사 · 준비사항, 다음 진료의 준비할 것으로 저장되어 같은 길이 */
    public const val NEXT_VISIT_PREP_NOTE_MAX_LENGTH: Int = VisitScheduleLimits.PREP_NOTE_MAX_LENGTH
}

/**
 * [저장하기]를 누를 때 "진료를 종료하시겠어요?"를 물을지, 요약을 처음 저장하는 오늘 진료만
 * 지난 진료이거나 이미 저장한 요약을 고칠 때는 종료할 진료가 없어 바로 저장
 */
public fun asksToEndVisit(
    visitDate: LocalDate,
    today: LocalDate,
    isSummarySaved: Boolean,
): Boolean = visitDate == today && !isSummarySaved

/** 다음 예약의 날짜 · 시각 · 검사 · 준비사항 칸을 보일지, [있어요]를 골랐을 때만 */
public val NextVisitAnswer?.showsNextVisitFields: Boolean
    get() = this == NextVisitAnswer.SCHEDULED

/**
 * 저장한 요약의 다음 예약을 요약에서 고칠 수 있는지, 저장된 날짜가 [today]보다 뒤이거나 없을 때만
 * 오늘이거나 지난 다음 진료는 이미 시작했거나 끝났을 수 있어, 고친 값이 버려지거나 지난 기록의 날짜가 바뀌는 것을 막음
 */
public fun isNextVisitEditable(
    savedNextVisitDate: LocalDate?,
    today: LocalDate,
): Boolean = savedNextVisitDate == null || savedNextVisitDate > today

/**
 * 저장할 값으로 정리, 앞뒤 공백을 지우고 빈 글자는 null로 바꿈
 * 다음 예약의 날짜 · 시각 · 검사 · 준비사항은 [있어요]를 골랐을 때만 남김
 */
public fun VisitSummary.normalized(): VisitSummary {
    val hasNextVisit = nextVisit.showsNextVisitFields
    return copy(
        heardExplanation = heardExplanation?.trim()?.takeIf { it.isNotEmpty() },
        nextVisitDate = nextVisitDate.takeIf { hasNextVisit },
        nextVisitTime = nextVisitTime.takeIf { hasNextVisit },
        nextVisitPrepNote = nextVisitPrepNote?.trim()?.takeIf { hasNextVisit && it.isNotEmpty() },
    )
}

/**
 * 요약의 다음 예약으로 만들 진료 일정, [있어요]를 고르고 날짜를 넣지 않았으면 만들지 않아 null
 * 병원 또는 진료과와 병은 이번 진료 [current]와 같게, 검사 · 준비사항은 준비할 것으로 옮김
 */
public fun VisitSummary.nextVisitSchedule(current: VisitSchedule): VisitSchedule? {
    val summary = normalized()
    val date = summary.nextVisitDate ?: return null
    return current.copy(date = date, time = summary.nextVisitTime, prepNote = summary.nextVisitPrepNote)
}
