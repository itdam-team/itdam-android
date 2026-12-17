package com.itdam.app.data.fake

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.today
import com.itdam.app.domain.model.VisitCard
import com.itdam.app.domain.model.VisitCardStatus
import com.itdam.app.domain.repository.VisitRepository
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.plus

/**
 * 가짜 진료 저장소, 진료 화면(#9) 전에도 홈 진료 카드를 볼 수 있도록 오늘 기준 가상 진료 두 개로 시작
 * 병원 이름과 남은 날 · 시각은 화면정의서 02-01 그림의 예시 값
 * 임시 - 진료 API 명세 확정되면 실제 저장소로 교체
 */
public class FakeVisitRepository(
    private val timeProvider: TimeProvider,
) : VisitRepository {
    private val visits: List<VisitCard> by lazy { sampleVisits(timeProvider.today()) }

    override suspend fun getUpcomingVisitCards(): ApiResult<List<VisitCard>> = ApiResult.Success(visits.sortedBy { it.dateTime })

    override suspend fun getVisitDays(
        from: LocalDate,
        to: LocalDate,
    ): ApiResult<Set<LocalDate>> = ApiResult.Success(visits.map { it.dateTime.date }.filter { it in from..to }.toSet())
}

private fun sampleVisits(today: LocalDate): List<VisitCard> =
    listOf(
        VisitCard(
            id = "sample-visit-1",
            dateTime = today.plus(FIRST_VISIT_DAYS_LATER, DateTimeUnit.DAY).atTime(FirstVisitTime),
            hospitalName = "예시내과",
            status = VisitCardStatus.BEFORE_MEMO,
        ),
        VisitCard(
            id = "sample-visit-2",
            dateTime = today.plus(SECOND_VISIT_DAYS_LATER, DateTimeUnit.DAY).atTime(SecondVisitTime),
            hospitalName = "예시안과",
            status = VisitCardStatus.BEFORE_MEMO,
        ),
    )

private const val FIRST_VISIT_DAYS_LATER = 2
private const val SECOND_VISIT_DAYS_LATER = 16
private val FirstVisitTime = LocalTime(hour = 14, minute = 0)
private val SecondVisitTime = LocalTime(hour = 10, minute = 0)
