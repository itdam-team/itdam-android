package com.itdam.app.feature.visit

import com.itdam.app.domain.model.VisitCard

/** 03-03 진료 확인 팝업 상태 */
internal sealed interface VisitConfirmUiState {
    /** 오늘 진료를 불러오는 중, 팝업을 아직 띄우지 않음 */
    data object Loading : VisitConfirmUiState

    /** 오늘 진료 가운데 [visit]이 맞는지 물음 */
    data class Asking(
        val visit: VisitCard,
    ) : VisitConfirmUiState

    /** 물어볼 오늘 진료가 없거나 불러오지 못해 03-04 진료 선택으로 감 */
    data object NothingToAsk : VisitConfirmUiState
}
