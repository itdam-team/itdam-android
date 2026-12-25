package com.itdam.app.feature.signup

import kotlinx.datetime.LocalDate

/** 01-03 기본 정보 입력 화면 상태, 달력 시트와 나가기 확인 팝업도 이 화면의 상태로 둠 */
internal data class BasicInfoUiState(
    val today: LocalDate,
    val savedForm: BasicInfoForm = BasicInfoForm(),
    val form: BasicInfoForm = BasicInfoForm(),
    val isCalendarOpen: Boolean = false,
    val isLeaveDialogOpen: Boolean = false,
    val isSaving: Boolean = false,
) {
    /** 저장하지 않은 입력이 있는지, 저장한 뒤 돌아왔으면 저장한 값에서 고쳤을 때만 참 */
    val hasUnsavedChanges: Boolean
        get() = form != savedForm

    /** [다음으로] 활성 여부, 이름 · 생년월일 · 성별을 채웠고 저장 중이 아닐 때 (이름은 공백만이면 안 됨) */
    val canSubmit: Boolean
        get() = form.toBasicInfo() != null && !isSaving
}

/** 01-03 기본 정보 입력 화면에 한 번만 전하는 일 */
internal sealed interface BasicInfoEvent {
    /** 기본 정보를 저장해 01-04로 이동 */
    data object Saved : BasicInfoEvent

    /** 저장에 실패해 이 화면에 머물고 토스트 표시 */
    data object SaveFailed : BasicInfoEvent
}
