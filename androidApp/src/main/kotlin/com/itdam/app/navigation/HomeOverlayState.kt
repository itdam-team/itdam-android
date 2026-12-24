package com.itdam.app.navigation

/**
 * 02-01 홈 위에 겹치는 상태, 02-02 추가 메뉴 · 05-01 건강 카드 시트 · 시트 위에 뜨는 팝업
 * [isHealthCardExpanded]는 시트가 올라오기 시작할 때부터 완전히 접힐 때까지 참
 * 휴대폰의 뒤로 가기는 추가 메뉴 → 시트 위의 팝업 → 시트 순서로 닫고, 모두 닫혀 있으면 앱 나가기
 */
internal data class HomeOverlayState(
    val isAddMenuOpen: Boolean = false,
    val isHealthCardExpanded: Boolean = false,
    val isPopupOnSheetOpen: Boolean = false,
    val expandsHealthCardOnReturn: Boolean = false,
) {
    /** 화면정의서 02-01: [+]는 건강 카드 시트가 접혀 있을 때만 보임 */
    val isAddButtonVisible: Boolean
        get() = !isHealthCardExpanded

    /** 휴대폰의 뒤로 가기를 이 상태가 받는지, 아니면 앱 나가기 */
    val handlesBack: Boolean
        get() = isAddMenuOpen || isPopupOnSheetOpen || isHealthCardExpanded

    /** 화면정의서 02-02: 시트가 펼쳐져 있으면 [+]가 없어 열 수 없음 */
    fun openAddMenu(): HomeOverlayState = if (isHealthCardExpanded) this else copy(isAddMenuOpen = true)

    /** 추가 메뉴의 [×]나 바깥을 눌러 닫음 */
    fun closeAddMenu(): HomeOverlayState = copy(isAddMenuOpen = false)

    /** 화면정의서 02-02: 추가 메뉴가 열린 동안은 바깥을 누르면 메뉴만 닫혀 시트를 펼칠 수 없음 */
    fun expandHealthCard(): HomeOverlayState = if (isAddMenuOpen) this else copy(isHealthCardExpanded = true)

    /** 시트를 접으면 시트 위의 팝업도 함께 닫힘 */
    fun collapseHealthCard(): HomeOverlayState = copy(isHealthCardExpanded = false, isPopupOnSheetOpen = false)

    /** 화면정의서 05-01: 03-03 진료 확인 팝업은 펼쳐진 시트 위에 겹쳐 뜸 */
    fun openPopupOnSheet(): HomeOverlayState = if (isHealthCardExpanded) copy(isPopupOnSheetOpen = true) else this

    /** 화면정의서 05-01: 팝업을 닫으면 펼쳐진 시트에 머묾 */
    fun closePopupOnSheet(): HomeOverlayState = copy(isPopupOnSheetOpen = false)

    /** 휴대폰의 뒤로 가기, 추가 메뉴 → 시트 위의 팝업 → 시트 순서로 하나만 닫음 */
    fun back(): HomeOverlayState =
        when {
            isAddMenuOpen -> closeAddMenu()
            isPopupOnSheetOpen -> closePopupOnSheet()
            isHealthCardExpanded -> collapseHealthCard()
            else -> this
        }

    /**
     * 시트나 시트 위의 팝업에서 다른 화면으로 갈 때 시트를 바로 숨기고, 돌아오면 펼칠 것만 기억
     * 시트는 별도 창이라 화면 전환 효과를 받지 않아 펼친 채로 두면 전환 위에 남음
     */
    fun leaveFromHealthCard(): HomeOverlayState =
        if (isHealthCardExpanded) {
            copy(isHealthCardExpanded = false, isPopupOnSheetOpen = false, expandsHealthCardOnReturn = true)
        } else {
            this
        }

    /** 시트에서 간 화면에서 [뒤로]로 돌아오면 숨겼던 시트를 다시 펼침 */
    fun returnFromOtherScreen(): HomeOverlayState =
        if (expandsHealthCardOnReturn) {
            copy(isHealthCardExpanded = true, expandsHealthCardOnReturn = false)
        } else {
            this
        }

    /**
     * 화면정의서 02-01: 다른 화면에서 홈으로 올 때([홈으로] · 알림 · 일정 저장)는 시트가 접힌 상태
     * 시트에서 간 화면에서 [뒤로]로 돌아올 때는 쓰지 않고 [returnFromOtherScreen]을 씀
     */
    fun arriveFromOtherScreen(): HomeOverlayState = HomeOverlayState()
}
