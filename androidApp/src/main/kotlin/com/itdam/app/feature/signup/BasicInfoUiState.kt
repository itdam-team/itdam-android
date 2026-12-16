package com.itdam.app.feature.signup

import com.itdam.app.domain.model.AboBloodType
import com.itdam.app.domain.model.Gender
import com.itdam.app.domain.model.RhType
import kotlinx.datetime.LocalDate

/** 01-03 기본 정보 입력 화면 상태, 달력 시트와 나가기 확인 팝업도 이 화면의 상태로 둠 */
internal data class BasicInfoUiState(
    val today: LocalDate,
    val name: String = "",
    val birthDate: LocalDate? = null,
    val gender: Gender? = null,
    val aboBloodType: AboBloodType? = null,
    val rhType: RhType? = null,
    val isCalendarOpen: Boolean = false,
    val isLeaveDialogOpen: Boolean = false,
    val isSaving: Boolean = false,
) {
    /** 저장하지 않은 입력이 있는지, 하나라도 입력했으면 참 */
    val hasInput: Boolean
        get() = name.isNotEmpty() || birthDate != null || gender != null || aboBloodType != null || rhType != null

    /** [다음으로] 활성 여부, 이름 · 생년월일 · 성별을 채웠고 저장 중이 아닐 때 (이름은 공백만이면 안 됨, 2026-12-14 사용자 결정) */
    val canSubmit: Boolean
        get() = name.isNotBlank() && birthDate != null && gender != null && !isSaving
}

/** 01-03 기본 정보 입력 화면에 한 번만 전하는 일 */
internal sealed interface BasicInfoEvent {
    /** 기본 정보를 저장해 01-04로 이동 */
    data object Saved : BasicInfoEvent

    /** 저장에 실패해 이 화면에 머물고 토스트 표시 */
    data object SaveFailed : BasicInfoEvent
}
