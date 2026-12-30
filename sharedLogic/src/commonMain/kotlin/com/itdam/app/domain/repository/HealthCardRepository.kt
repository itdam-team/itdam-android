package com.itdam.app.domain.repository

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.HealthCard

/** 05-01 건강 카드 내용 조회 */
public interface HealthCardRepository {
    /** 시트를 펼칠 때 기본 정보 · 문진 요약 · 먹는 약과 공개 항목 조회 */
    public suspend fun getHealthCard(): ApiResult<HealthCard>
}
