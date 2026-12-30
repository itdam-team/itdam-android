package com.itdam.app.feature.questionnaire

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.map
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.today
import com.itdam.app.domain.repository.SignupRepository
import com.itdam.app.domain.rule.selectableYears

/**
 * 01-11 연도 고르기 시트에 보여 줄 연도, 기본 정보의 태어난 해부터 올해까지
 * 기본 정보가 없으면 올해만 보여 줌
 */
internal suspend fun SignupRepository.loadSelectableYears(timeProvider: TimeProvider): ApiResult<List<Int>> {
    val currentYear = timeProvider.today().year
    return getBasicInfo().map { info -> selectableYears(birthYear = info?.birthDate?.year ?: currentYear, currentYear = currentYear) }
}
