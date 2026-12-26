package com.itdam.app.feature.settings

import com.itdam.app.feature.questionnaire.LoadState
import com.itdam.app.feature.signup.BasicInfoForm
import kotlinx.datetime.LocalDate

/**
 * 06-02 정보수정 화면 상태, 달력 시트와 확인 팝업도 이 화면의 상태로 둠
 *
 * @param savedForm 불러온 저장 값, 고친 값이 있는지 견줄 때 사용
 * @param accountDialog 떠 있는 로그아웃 · 탈퇴 확인 팝업, 없으면 null
 */
internal data class BasicInfoEditUiState(
    val today: LocalDate,
    val loadState: LoadState = LoadState.Loading,
    val savedForm: BasicInfoForm = BasicInfoForm(),
    val form: BasicInfoForm = BasicInfoForm(),
    val isCalendarOpen: Boolean = false,
    val isLeaveDialogOpen: Boolean = false,
    val accountDialog: AccountDialog? = null,
    val isSaving: Boolean = false,
) {
    val hasUnsavedChanges: Boolean
        get() = form != savedForm

    /** 확인 팝업이 하나라도 열려 있는지, 버튼을 거의 동시에 눌러도 팝업이 뜬 채 저장되지 않게 하는 데 씀 */
    val isAnyDialogOpen: Boolean
        get() = isLeaveDialogOpen || accountDialog != null

    /** [저장하기] 활성 여부, 이름 · 생년월일 · 성별이 채워졌고 저장 중이 아닐 때 */
    val canSave: Boolean
        get() = loadState == LoadState.Loaded && form.toBasicInfo() != null && !isSaving
}

/** 06-02의 계정 확인 팝업 */
internal enum class AccountDialog {
    LOGOUT,
    WITHDRAW,
}

/** 06-02 정보수정 화면에 한 번만 전하는 일 */
internal sealed interface BasicInfoEditEvent {
    /** 고친 값을 저장해 06-01로 이동 */
    data object Saved : BasicInfoEditEvent

    /** 로그아웃하거나 탈퇴해 01-01로 이동 */
    data object SignedOut : BasicInfoEditEvent

    /** 저장에 실패해 이 화면에 머물고 토스트 표시 */
    data object SaveFailed : BasicInfoEditEvent

    /** 로그아웃에 실패해 이 화면에 머물고 토스트 표시 */
    data object LogoutFailed : BasicInfoEditEvent

    /** 탈퇴에 실패해 이 화면에 머물고 토스트 표시 */
    data object WithdrawFailed : BasicInfoEditEvent
}
