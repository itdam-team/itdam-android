package com.itdam.app.feature.visit

import com.itdam.app.domain.model.VisitSchedule

/** 03-02 등록 완료 화면 상태 */
internal data class VisitScheduleDoneUiState(
    val schedule: VisitSchedule? = null,
    val isLoading: Boolean = true,
    val isLoadFailed: Boolean = false,
)
