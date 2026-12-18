package com.itdam.app.domain.rule

import com.itdam.app.domain.model.VisitDisease
import com.itdam.app.domain.model.VisitSchedule
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * 03-02 진료 일정 입력 칸의 최대 글자 수
 * 임시 - 진료 일정 API 배포되면 교체, 지금 값은 API 명세 v0.3.1 `AppointmentInput`
 */
public object VisitScheduleLimits {
    /** 병원 또는 진료과 */
    public const val HOSPITAL_TEXT_MAX_LENGTH: Int = 100

    /** 그 밖의 진료일 때 적는 병명 */
    public const val CUSTOM_DISEASE_NAME_MAX_LENGTH: Int = 50

    /** 준비할 것, 03-09 검사 · 준비사항이 그대로 들어와 같은 길이 */
    public const val PREP_NOTE_MAX_LENGTH: Int = 1000
}

/** 방문일로 고를 수 있는지, 오늘보다 과거 날짜는 고를 수 없음 */
public fun isSelectableVisitDate(
    date: LocalDate,
    today: LocalDate,
): Boolean = date >= today

/** [일정 저장]을 누를 수 있는지, 병원 또는 진료과와 방문일을 채워야 함 */
public fun canSaveVisitSchedule(
    hospitalText: String,
    date: LocalDate?,
    today: LocalDate,
): Boolean = hospitalText.isNotBlank() && date != null && isSelectableVisitDate(date, today)

/**
 * 저장할 값으로 정리, 앞뒤 공백을 지우고 빈 글자는 null로 바꿈
 * 병명은 그 밖의 진료를 골랐을 때만 남김
 */
public fun VisitSchedule.normalized(): VisitSchedule =
    copy(
        hospitalText = hospitalText.trim(),
        customDiseaseName = customDiseaseName?.trim()?.takeIf { disease == VisitDisease.OTHER && it.isNotEmpty() },
        prepNote = prepNote?.trim()?.takeIf { it.isNotEmpty() },
    )

/** 03-02 방문 시간 칩, High fi 값대로 8:00부터 19:00까지 30분 간격 */
public val visitTimeSlots: List<LocalTime> =
    (FIRST_SLOT_MINUTES..LAST_SLOT_MINUTES step SLOT_INTERVAL_MINUTES).map { minutes ->
        LocalTime(hour = minutes / MINUTES_PER_HOUR, minute = minutes % MINUTES_PER_HOUR)
    }

private const val MINUTES_PER_HOUR = 60
private const val FIRST_SLOT_MINUTES = 8 * MINUTES_PER_HOUR
private const val LAST_SLOT_MINUTES = 19 * MINUTES_PER_HOUR
private const val SLOT_INTERVAL_MINUTES = 30
