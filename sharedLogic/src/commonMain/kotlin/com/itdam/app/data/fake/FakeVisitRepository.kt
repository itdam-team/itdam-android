package com.itdam.app.data.fake

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.today
import com.itdam.app.domain.model.VisitCard
import com.itdam.app.domain.model.VisitCardStatus
import com.itdam.app.domain.model.VisitSchedule
import com.itdam.app.domain.repository.VisitRepository
import com.itdam.app.domain.rule.VisitCardOrder
import com.itdam.app.domain.rule.normalized
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus

/**
 * 가짜 진료 저장소, 오늘 기준 가상 진료 두 개로 시작하고 저장 · 수정 · 삭제를 메모리에 반영
 * 병원 이름과 남은 날 · 시각은 화면정의서 02-01 그림의 예시 값
 * 임시 - 진료 API 명세 확정되면 실제 저장소로 교체
 */
public class FakeVisitRepository(
    private val timeProvider: TimeProvider,
) : VisitRepository {
    private val visits: MutableList<FakeVisit> by lazy { sampleVisits(timeProvider.today()).toMutableList() }
    private var nextId = FIRST_CREATED_ID

    override suspend fun getUpcomingVisitCards(): ApiResult<List<VisitCard>> {
        val today = timeProvider.today()
        val cards = visits.filter { it.schedule.date >= today }.map { it.toCard(today) }
        return ApiResult.Success(cards.sortedWith(VisitCardOrder))
    }

    override suspend fun getVisitDays(
        from: LocalDate,
        to: LocalDate,
    ): ApiResult<Set<LocalDate>> = ApiResult.Success(visits.map { it.schedule.date }.filter { it in from..to }.toSet())

    override suspend fun getVisitSchedule(visitId: String): ApiResult<VisitSchedule> {
        val visit = visits.find { it.id == visitId } ?: return notFound()
        return ApiResult.Success(visit.schedule)
    }

    override suspend fun createVisitSchedule(schedule: VisitSchedule): ApiResult<String> {
        val id = "$CREATED_ID_PREFIX${nextId++}"
        visits += FakeVisit(id = id, schedule = schedule.normalized())
        return ApiResult.Success(id)
    }

    override suspend fun updateVisitSchedule(
        visitId: String,
        schedule: VisitSchedule,
    ): ApiResult<Unit> {
        val index = visits.indexOfFirst { it.id == visitId }
        if (index < 0) return notFound()
        val visit = visits[index]
        val normalized = schedule.normalized()
        // 화면정의서 03-02: 날짜를 뒤로 바꾸면 진료 카드가 진료 전 상태로 돌아감
        val isPostponed = normalized.date > timeProvider.today()
        visits[index] = visit.copy(schedule = normalized, isStarted = visit.isStarted && !isPostponed)
        return ApiResult.Success(Unit)
    }

    override suspend fun deleteVisitSchedule(visitId: String): ApiResult<Unit> {
        if (!visits.removeAll { it.id == visitId }) return notFound()
        return ApiResult.Success(Unit)
    }
}

/** 가짜 서버가 들고 있는 진료 하나, 메모를 적었는지와 진료를 시작했는지로 카드 상태를 정함 */
private data class FakeVisit(
    val id: String,
    val schedule: VisitSchedule,
    val hasMemo: Boolean = false,
    val isStarted: Boolean = false,
)

private fun FakeVisit.toCard(today: LocalDate): VisitCard =
    VisitCard(
        id = id,
        date = schedule.date,
        time = schedule.time,
        hospitalName = schedule.hospitalText,
        status =
            when {
                schedule.date == today && isStarted -> VisitCardStatus.VISIT_STARTED
                schedule.date == today -> VisitCardStatus.VISIT_DAY
                hasMemo -> VisitCardStatus.AFTER_MEMO
                else -> VisitCardStatus.BEFORE_MEMO
            },
    )

private fun <T> notFound(): ApiResult<T> = ApiResult.UnknownError(NoSuchElementException(NOT_FOUND_MESSAGE))

private fun sampleVisits(today: LocalDate): List<FakeVisit> =
    listOf(
        FakeVisit(
            id = "sample-visit-1",
            schedule =
                VisitSchedule(
                    hospitalText = "예시내과",
                    date = today.plus(FIRST_VISIT_DAYS_LATER, DateTimeUnit.DAY),
                    time = FirstVisitTime,
                ),
        ),
        FakeVisit(
            id = "sample-visit-2",
            schedule =
                VisitSchedule(
                    hospitalText = "예시안과",
                    date = today.plus(SECOND_VISIT_DAYS_LATER, DateTimeUnit.DAY),
                    time = SecondVisitTime,
                ),
        ),
    )

private const val FIRST_VISIT_DAYS_LATER = 2
private const val SECOND_VISIT_DAYS_LATER = 16
private val FirstVisitTime = LocalTime(hour = 14, minute = 0)
private val SecondVisitTime = LocalTime(hour = 10, minute = 0)
private const val FIRST_CREATED_ID = 1
private const val CREATED_ID_PREFIX = "visit-"
private const val NOT_FOUND_MESSAGE = "진료 일정 없음"
