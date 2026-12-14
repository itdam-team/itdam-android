package com.itdam.app.domain.model

import kotlinx.datetime.LocalDate

/**
 * 01-03 기본 정보, 건강 카드와 진료 요약의 머리말에 쓰임
 * 혈액형은 임시로 선택 항목이라 비워 둘 수 있음 (2026-12-14 사용자 결정)
 */
public data class BasicInfo(
    public val name: String,
    public val birthDate: LocalDate,
    public val gender: Gender,
    public val aboBloodType: AboBloodType?,
    public val rhType: RhType?,
)

/** 성별, 남 · 여 중 하나 */
public enum class Gender {
    MALE,
    FEMALE,
}

/** ABO 혈액형 */
public enum class AboBloodType {
    A,
    B,
    AB,
    O,
}

/** Rh 혈액형, RH+ · RH- */
public enum class RhType {
    POSITIVE,
    NEGATIVE,
}
