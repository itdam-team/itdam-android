package com.itdam.app.domain.repository

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.VisitCard
import com.itdam.app.domain.model.VisitMemo
import com.itdam.app.domain.model.VisitSchedule
import kotlinx.datetime.LocalDate

/** 진료 일정 조회 · 저장 · 수정 · 삭제와 03-05 커닝페이퍼의 진료 메모 · 진료 시작 기록 */
public interface VisitRepository {
    /** 다가오는 진료 카드 목록 조회, 가까운 진료부터 */
    public suspend fun getUpcomingVisitCards(): ApiResult<List<VisitCard>>

    /** 다가오는 진료와 지난 진료 카드 모두 조회, 03-01 진료 전체보기에서 기간 · 탭으로 거름 */
    public suspend fun getAllVisitCards(): ApiResult<List<VisitCard>>

    /** [from]부터 [to]까지(둘 다 포함) 가운데 진료가 있는 날짜 조회 */
    public suspend fun getVisitDays(
        from: LocalDate,
        to: LocalDate,
    ): ApiResult<Set<LocalDate>>

    /** 진료 일정 하나 조회, 03-02 수정 상태에 채울 값 */
    public suspend fun getVisitSchedule(visitId: String): ApiResult<VisitSchedule>

    /** 새 진료 일정 저장, 만든 진료의 id를 돌려줌 */
    public suspend fun createVisitSchedule(schedule: VisitSchedule): ApiResult<String>

    /** 진료 일정 수정 */
    public suspend fun updateVisitSchedule(
        visitId: String,
        schedule: VisitSchedule,
    ): ApiResult<Unit>

    /** 진료 일정 삭제, 그 진료에 적어 둔 질문 · 메모 · 수치도 함께 지움 */
    public suspend fun deleteVisitSchedule(visitId: String): ApiResult<Unit>

    /** 진료 하나의 질문 · 메모 · 수치 조회 */
    public suspend fun getVisitMemo(visitId: String): ApiResult<VisitMemo>

    /**
     * 질문 · 메모 · 수치를 한 번에 저장, 보낸 목록에 없는 항목은 지움
     * 처음 저장하는 메모 항목에는 저장 시각을 붙이고, 질문 · 메모 · 수치 가운데 하나라도 있으면 진료 카드가 메모 뒤 상태가 됨
     */
    public suspend fun saveVisitMemo(
        visitId: String,
        memo: VisitMemo,
    ): ApiResult<Unit>

    /** 오늘 진료의 진료 시작 기록, 진료 카드가 진료 시작함 상태가 됨 */
    public suspend fun startVisit(visitId: String): ApiResult<Unit>
}
