package com.itdam.app.feature.healthcard

import com.itdam.app.domain.model.AboBloodType
import com.itdam.app.domain.model.Gender
import com.itdam.app.domain.model.HealthCardSharingItem
import com.itdam.app.domain.model.MedicalHistoryItem
import com.itdam.app.domain.model.RecordPeriod
import com.itdam.app.domain.model.RhType
import com.itdam.app.feature.home.monthDayText
import com.itdam.app.feature.questionnaire.displayText
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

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

/** "1958.03.02" 형식 */
internal fun LocalDate.dotText(): String = listOf(year, month.number, day).joinToString(".") { it.toString().padStart(TWO_DIGITS, '0') }

internal val Gender.label: String
    get() =
        when (this) {
            Gender.MALE -> "남"
            Gender.FEMALE -> "여"
        }

internal val RhType.label: String
    get() =
        when (this) {
            RhType.POSITIVE -> "RH+"
            RhType.NEGATIVE -> "RH-"
        }

internal val AboBloodType.label: String
    get() = "${name}형"

/** 수술 · 입원 · 몸속 기구 칩, 예: "스텐트 (2021)" · "가상 수술 (5~10년 전)", 시기를 비워 두었으면 이름만 */
internal val MedicalHistoryItem.text: String
    get() {
        val periodText =
            when (val period = period) {
                null -> return name
                is RecordPeriod.Year -> period.year.toString()
                else -> period.displayText
            }
        return "$name ($periodText)"
    }

private const val TWO_DIGITS = 2
