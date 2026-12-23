package com.itdam.app.feature.healthcard

import com.itdam.app.domain.model.HealthCardSharingItem
import com.itdam.app.feature.home.monthDayText
import kotlinx.datetime.LocalDate

/** 05-03 토글과 05-01 구역 제목에 쓰는 항목 이름 */
internal val HealthCardSharingItem.label: String
    get() =
        when (this) {
            HealthCardSharingItem.BLOOD_TYPE -> "혈액형"
            HealthCardSharingItem.MEDICATIONS -> "먹는 약"
            HealthCardSharingItem.DRUG_REACTIONS -> "약 반응"
            HealthCardSharingItem.DISEASES -> "진단받은 병"
            HealthCardSharingItem.MEDICAL_HISTORY -> "수술 · 입원 · 몸속 기구"
        }

/** "2026년 12월 2일" 형식 */
internal fun LocalDate.yearMonthDayText(): String = "${year}년 ${monthDayText()}"
