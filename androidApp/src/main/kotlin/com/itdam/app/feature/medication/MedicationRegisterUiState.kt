package com.itdam.app.feature.medication

import com.itdam.app.domain.model.MedicationBundle

/** 04-04 무슨 약인가요? 화면 상태, 적는 중인 묶음 이름과 이 화면에 들어온 뒤 저장한 약봉투 */
internal data class MedicationRegisterUiState(
    val bundleName: String = "",
    val savedBundleIds: List<String> = emptyList(),
    val savedBundles: List<MedicationBundle> = emptyList(),
    val isLeaveDialogOpen: Boolean = false,
) {
    /** 묶음 이름을 적어야 [직접 등록]을 누를 수 있음 */
    val canRegister: Boolean
        get() = bundleName.isNotBlank()

    /** 약봉투를 하나라도 저장해야 [다음으로]를 누를 수 있음, 이름만 적은 것은 세지 않음 */
    val canGoNext: Boolean
        get() = savedBundleIds.isNotEmpty()
}
