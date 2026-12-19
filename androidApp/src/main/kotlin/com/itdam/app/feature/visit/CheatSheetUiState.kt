package com.itdam.app.feature.visit

import com.itdam.app.domain.model.VisitDisease
import com.itdam.app.domain.model.VisitMemo

/**
 * 03-05 커닝페이퍼 상태
 *
 * @param isWritingAhead 미리 적는 상태인지, 아니면 진료 중 상태
 * @param hospitalText 이 진료의 병원 또는 진료과
 * @param disease 이 진료의 병, 미리 적는 상태의 수치 칸을 정함
 * @param memo 저장된 질문 · 메모 · 수치
 */
internal data class CheatSheetUiState(
    val isWritingAhead: Boolean,
    val hospitalText: String = "",
    val disease: VisitDisease? = null,
    val memo: VisitMemo = VisitMemo(),
    val isLoading: Boolean = true,
    val isLoadFailed: Boolean = false,
)
