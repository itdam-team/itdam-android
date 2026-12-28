package com.itdam.app.domain.repository

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.VisitCard
import com.itdam.app.domain.model.VisitMemo
import com.itdam.app.domain.model.VisitSchedule
import com.itdam.app.domain.model.VisitSummary
import kotlinx.datetime.LocalDate

/** 진료 일정 조회 · 저장 · 수정 · 삭제와 03-05 커닝페이퍼의 진료 메모 · 진료 시작 기록, 03-09 진료 요약 */
public interface VisitRepository {
    /** 다가오는 진료 카드 목록 조회, 가까운 진료부터, 요약까지 저장한 오늘 진료는 지난 진료라 제외 */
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

    /** 진료 일정 삭제, 그 진료에 적어 둔 질문 · 메모 · 수치 · 요약도 함께 지우고 요약으로 만든 다음 진료 일정은 남김 */
    public suspend fun deleteVisitSchedule(visitId: String): ApiResult<Unit>

    /** 진료 하나의 질문 · 메모 · 수치 조회 */
    public suspend fun getVisitMemo(visitId: String): ApiResult<VisitMemo>

    /**
     * 질문 · 메모 · 수치를 한 번에 저장, 보낸 목록에 없는 항목은 지움
     * 질문이나 메모가 있으면 진료 카드가 메모 뒤 상태가 됨. 서버는 수치만 저장한 진료를 메모 전 상태로 두고 메모 항목의 저장 시각을 남기지 않음
     * 저장된 혈압은 서버에서 지울 수 없어, 비워서 저장하면 실패
     */
    public suspend fun saveVisitMemo(
        visitId: String,
        memo: VisitMemo,
    ): ApiResult<Unit>

    /** 오늘 진료의 진료 시작 기록, 진료 카드가 진료 시작함 상태가 됨 */
    public suspend fun startVisit(visitId: String): ApiResult<Unit>

    /**
     * 진료 하나의 수치와 요약 조회, 요약을 저장하기 전이면 03-05에서 적은 수치만 채워 돌려줌
     * 요약으로 만든 다음 진료를 지웠으면 다음 예약의 날짜와 시각을 비워, 다시 저장해도 지운 진료가 생기지 않음
     * 서버는 지운 다음 진료를 날짜를 넣지 않은 [있어요]와 구분해 주지 않아, 답과 준비사항은 남을 수 있음
     */
    public suspend fun getVisitSummary(visitId: String): ApiResult<VisitSummary>

    /**
     * 요약과 수치를 저장, 그 진료는 지난 진료가 됨
     * 다음 예약 날짜가 있으면 다음 진료 일정도 만들고, 다시 저장하면 앞서 만든 일정을 고침
     */
    public suspend fun saveVisitSummary(
        visitId: String,
        summary: VisitSummary,
    ): ApiResult<Unit>
}
