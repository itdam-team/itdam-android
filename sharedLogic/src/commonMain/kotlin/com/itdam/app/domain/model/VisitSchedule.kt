package com.itdam.app.domain.model

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * 03-02 진료 일정 입력값, 화면정의서 03-02 데이터 표 기준
 *
 * @param hospitalText 병원 또는 진료과, 적은 글자 그대로 진료 카드에 표시
 * @param time 방문 시간, 고르지 않으면 null
 * @param disease 어떤 병으로 가는지, 고르지 않으면 null
 * @param customDiseaseName [disease]가 [VisitDisease.OTHER]일 때만 적은 병명
 * @param prepNote 준비할 것
 */
public data class VisitSchedule(
    public val hospitalText: String,
    public val date: LocalDate,
    public val time: LocalTime? = null,
    public val disease: VisitDisease? = null,
    public val customDiseaseName: String? = null,
    public val prepNote: String? = null,
)

/** 03-02 "어떤 병으로 가나요?" 선택지, 고른 병에 따라 03-05 · 03-09의 수치 칸이 정해짐 */
public enum class VisitDisease {
    /** 고혈압, 혈압 칸 */
    HYPERTENSION,

    /** 당뇨병, 혈당 칸 */
    DIABETES,

    /** 그 밖의 진료, 수치 칸 없음 */
    OTHER,
}
