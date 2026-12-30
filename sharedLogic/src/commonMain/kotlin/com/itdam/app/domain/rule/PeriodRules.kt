package com.itdam.app.domain.rule

/**
 * 01-11 연도 고르기 시트에 보여 줄 연도, 올해부터 태어난 해까지 최근 연도가 위로 오도록 나열
 * 태어난 해가 올해보다 뒤로 잘못 들어와도 올해 한 해는 보여 줌
 */
public fun selectableYears(
    birthYear: Int,
    currentYear: Int,
): List<Int> = (currentYear downTo minOf(birthYear, currentYear)).toList()
