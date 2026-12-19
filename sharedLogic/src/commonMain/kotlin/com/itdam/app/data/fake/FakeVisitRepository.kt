package com.itdam.app.data.fake

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.nowLocal
import com.itdam.app.core.time.today
import com.itdam.app.domain.model.VisitCard
import com.itdam.app.domain.model.VisitCardStatus
import com.itdam.app.domain.model.VisitDisease
import com.itdam.app.domain.model.VisitMemo
import com.itdam.app.domain.model.VisitMemoNote
import com.itdam.app.domain.model.VisitSchedule
import com.itdam.app.domain.repository.VisitRepository
import com.itdam.app.domain.rule.VisitCardOrder
import com.itdam.app.domain.rule.hasWrittenItems
import com.itdam.app.domain.rule.normalized
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * 가짜 진료 저장소, 오늘 기준 다가오는 진료 두 개와 지난 진료 두 개로 시작하고 저장 · 수정 · 삭제를 메모리에 반영
 * 병원 이름과 남은 날 · 시각은 화면정의서 02-01 · 03-01 그림, 첫 진료의 질문 · 메모는 03-05 그림의 예시 값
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

    override suspend fun getAllVisitCards(): ApiResult<List<VisitCard>> {
        val today = timeProvider.today()
        return ApiResult.Success(visits.map { it.toCard(today) }.sortedWith(VisitCardOrder))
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

    override suspend fun getVisitMemo(visitId: String): ApiResult<VisitMemo> {
        val visit = visits.find { it.id == visitId } ?: return notFound()
        return ApiResult.Success(visit.memo)
    }

    override suspend fun saveVisitMemo(
        visitId: String,
        memo: VisitMemo,
    ): ApiResult<Unit> {
        val index = visits.indexOfFirst { it.id == visitId }
        if (index < 0) return notFound()
        val visit = visits[index]
        val savedAt = timeProvider.nowLocal()
        val normalized = memo.normalized()
        // 서버처럼 처음 저장하는 메모 항목에만 저장 시각을 붙이고, 고른 병에 맞지 않는 수치 칸은 버림
        val saved =
            normalized.copy(
                notes = normalized.notes.map { it.copy(writtenAt = it.writtenAt ?: savedAt) },
                bloodPressure = normalized.bloodPressure.takeIf { visit.schedule.disease == VisitDisease.HYPERTENSION },
                bloodSugar = normalized.bloodSugar.takeIf { visit.schedule.disease == VisitDisease.DIABETES },
            )
        visits[index] = visit.copy(memo = saved)
        return ApiResult.Success(Unit)
    }

    override suspend fun startVisit(visitId: String): ApiResult<Unit> {
        val index = visits.indexOfFirst { it.id == visitId }
        if (index < 0) return notFound()
        val visit = visits[index]
        // API 명세 v0.3.1: 오늘 진료가 아니면 진료 시작을 기록하지 않음 (NOT_TODAY_APPOINTMENT)
        if (visit.schedule.date != timeProvider.today()) {
            return ApiResult.UnknownError(IllegalStateException(NOT_TODAY_MESSAGE))
        }
        visits[index] = visit.copy(isStarted = true)
        return ApiResult.Success(Unit)
    }
}

/** 가짜 서버가 들고 있는 진료 하나, 날짜 · 메모를 적었는지 · 진료를 시작했는지로 카드 상태를 정함 */
private data class FakeVisit(
    val id: String,
    val schedule: VisitSchedule,
    val memo: VisitMemo = VisitMemo(),
    val isStarted: Boolean = false,
    val hasSummary: Boolean = false,
)

private fun FakeVisit.toCard(today: LocalDate): VisitCard =
    VisitCard(
        id = id,
        date = schedule.date,
        time = schedule.time,
        hospitalName = schedule.hospitalText,
        hasSummary = hasSummary,
        status =
            when {
                schedule.date < today -> VisitCardStatus.COMPLETED
                schedule.date == today && isStarted -> VisitCardStatus.VISIT_STARTED
                schedule.date == today -> VisitCardStatus.VISIT_DAY
                memo.hasWrittenItems -> VisitCardStatus.AFTER_MEMO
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
                    disease = VisitDisease.HYPERTENSION,
                ),
            memo = sampleMemo(today),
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
        FakeVisit(
            id = "sample-visit-past-1",
            schedule =
                VisitSchedule(
                    hospitalText = "예시내과",
                    date = today.minus(FIRST_PAST_VISIT_DAYS_AGO, DateTimeUnit.DAY),
                    time = FirstVisitTime,
                ),
            hasSummary = true,
        ),
        FakeVisit(
            id = "sample-visit-past-2",
            schedule =
                VisitSchedule(
                    hospitalText = "예시정형외과",
                    date = today.minus(SECOND_PAST_VISIT_DAYS_AGO, DateTimeUnit.DAY),
                    time = SecondVisitTime,
                ),
        ),
    )

private fun sampleMemo(today: LocalDate): VisitMemo =
    VisitMemo(
        questions = listOf("여기 아픈데 괜찮은 건가요?", "혈압약은 계속 먹나요?"),
        notes = listOf(VisitMemoNote(text = "약 먹고 머리 아팠음", writtenAt = sampleNoteWrittenAt(today))),
    )

private fun sampleNoteWrittenAt(today: LocalDate): LocalDateTime =
    today.minus(SAMPLE_NOTE_DAYS_AGO, DateTimeUnit.DAY).atTime(SampleNoteTime)

private const val FIRST_VISIT_DAYS_LATER = 2
private const val SECOND_VISIT_DAYS_LATER = 16

// 화면정의서 03-01 그림의 10월 25일 · 9월 27일 지난 진료를 오늘(11월 20일) 기준 날 수로 옮김
private const val FIRST_PAST_VISIT_DAYS_AGO = 26
private const val SECOND_PAST_VISIT_DAYS_AGO = 54
private val FirstVisitTime = LocalTime(hour = 14, minute = 0)
private val SecondVisitTime = LocalTime(hour = 10, minute = 0)
private const val FIRST_CREATED_ID = 1
private const val CREATED_ID_PREFIX = "visit-"
private const val NOT_FOUND_MESSAGE = "진료 일정 없음"
private const val NOT_TODAY_MESSAGE = "오늘 진료가 아님"

// 화면정의서 03-05 그림의 메모 작성 시각 16:32
private const val SAMPLE_NOTE_DAYS_AGO = 1
private val SampleNoteTime = LocalTime(hour = 16, minute = 32)
