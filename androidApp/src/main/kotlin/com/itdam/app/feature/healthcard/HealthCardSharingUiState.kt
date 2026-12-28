package com.itdam.app.feature.healthcard

import com.itdam.app.domain.model.HealthCardSharingItem
import com.itdam.app.domain.model.HealthCardSharingSettings
import com.itdam.app.feature.questionnaire.LoadState

/**
 * 05-03 건강 카드 공개 설정 화면 상태
 *
 * @param settings 불러온 공개 설정, 불러오기 전이면 null, 토글은 저장을 기다리지 않고 바로 반영
 * @param isSavingItems 공개 항목을 저장하는 중, 이때 누른 토글도 이어서 저장
 * @param isSaving 열람 동의나 철회를 저장하는 중
 */
internal data class HealthCardSharingUiState(
    val loadState: LoadState = LoadState.Loading,
    val settings: HealthCardSharingSettings? = null,
    val isWithdrawDialogOpen: Boolean = false,
    val isSavingItems: Boolean = false,
    val isSaving: Boolean = false,
) {
    /** 의료진 열람에 동의했는지, 동의 전에는 안내와 [동의하고 계속]을 보여 줌 */
    val isConsented: Boolean
        get() = settings?.consentedOn != null

    /** 항목 토글을 누를 수 있는지, 동의 전과 동의 · 철회를 저장하는 중에는 누를 수 없음 */
    val canToggle: Boolean
        get() = isConsented && !isSaving

    /** 저장하는 중이라 화면을 나가거나 동의 · 철회를 할 수 없는지 */
    val isBusy: Boolean
        get() = isSaving || isSavingItems

    /** 보여 줄 항목을 모두 꺼 QR을 만들 수 없는지 */
    val hasNoVisibleItem: Boolean
        get() = isConsented && settings?.visibleItems.isNullOrEmpty()

    fun isVisible(item: HealthCardSharingItem): Boolean = item in settings?.visibleItems.orEmpty()
}

/** 05-03에서 화면 밖으로 알리는 일 */
internal sealed interface HealthCardSharingEvent {
    /** [동의하고 계속]으로 열람 동의를 저장함, 들어온 화면으로 돌아감 */
    data object Agreed : HealthCardSharingEvent

    /** 동의하는 사이 동의 문서가 바뀌어 저장하지 않음, 이 화면에 머물며 다시 확인하도록 토스트 표시 */
    data object DocumentsChanged : HealthCardSharingEvent

    data object SaveFailed : HealthCardSharingEvent
}
