package com.itdam.app.feature.medication

import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.rule.MedicationList
import com.itdam.app.domain.rule.medicationList
import com.itdam.app.feature.questionnaire.LoadState
import kotlinx.datetime.LocalDate

/**
 * 04-02 먹는 약 화면 상태, 등록한 약봉투와 펼친 약봉투 · 고치는 중인 약
 *
 * @param notificationAskedBundleId 복약 알림을 받을지 묻고 있는 약봉투, 묻지 않으면 null
 * @param missing 이미 삭제됐다고 안내하고 있는 것, 안내하지 않으면 null
 */
internal data class MedicationListUiState(
    val today: LocalDate,
    val loadState: LoadState = LoadState.Loading,
    val bundles: List<MedicationBundle> = emptyList(),
    val expandedBundleIds: Set<String> = emptySet(),
    val editing: EditingListMedication? = null,
    val isSaving: Boolean = false,
    val notificationAskedBundleId: String? = null,
    val missing: MissingMedication? = null,
) {
    /** 먹는 약봉투와 모두 끝난 약봉투, 제목 옆에 쓸 약의 수 */
    val list: MedicationList
        get() = medicationList(bundles, today)
}

/**
 * 목록에서 연필을 눌러 04-06 시트로 고치는 약
 *
 * @param startDate 그 약이 든 약봉투의 먹기 시작한 날, 시트의 끝나는 날 안내에 씀
 */
internal data class EditingListMedication(
    val medicationId: String,
    val startDate: LocalDate,
    val sheet: EditingMedication,
)

/** 04-02에서 화면 밖으로 알리는 일 */
internal sealed interface MedicationListEvent {
    /** 약을 저장하지 못함, 시트와 입력은 그대로 두고 시트 안에 「저장하지 못했어요」 토스트 */
    data object SaveFailed : MedicationListEvent

    /** 복약 알림을 저장하지 못함, 팝업은 그대로 두고 화면에 「저장하지 못했어요」 토스트 */
    data object NotificationSaveFailed : MedicationListEvent
}
