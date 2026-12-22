package com.itdam.app.feature.medication

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.repository.MedicationBundleRepository
import com.itdam.app.domain.rule.MedicationLimits
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 04-04 무슨 약인가요?, 묶음 이름 입력과 04-05에서 저장하고 돌아온 약봉투 모으기 */
internal class MedicationRegisterViewModel(
    private val medicationBundleRepository: MedicationBundleRepository,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(MedicationRegisterUiState())
    val uiState: StateFlow<MedicationRegisterUiState> = mutableUiState.asStateFlow()

    /** 묶음 이름 칸 입력, 최대 글자 수를 넘는 글자는 받지 않음 */
    fun changeBundleName(name: String) {
        mutableUiState.update { it.copy(bundleName = name.take(MedicationLimits.BUNDLE_NAME_MAX_LENGTH)) }
    }

    /** 04-05에서 약봉투를 저장하고 돌아옴, 이름 칸을 비우고 카드로 쌓음 */
    fun onBundleSaved(bundleId: String) {
        mutableUiState.update { state ->
            state.copy(bundleName = "", savedBundleIds = (state.savedBundleIds + bundleId).distinct())
        }
        refreshBundles()
    }

    /** 이 화면에 들어온 뒤 저장한 약봉투만 다시 조회, 불러오지 못하면 보이던 카드 유지 */
    fun refreshBundles() {
        if (mutableUiState.value.savedBundleIds.isEmpty()) return
        viewModelScope.launch {
            val result = medicationBundleRepository.getBundles()
            if (result !is ApiResult.Success) return@launch
            mutableUiState.update { state ->
                state.copy(savedBundles = state.savedBundleIds.mapNotNull { id -> result.data.find { it.id == id } })
            }
        }
    }

    /** [뒤로], 이름을 적어 두었으면 확인 팝업을 띄우고 참을 돌려줌, 저장한 약봉투는 이미 등록되어 묻지 않음 */
    fun requestLeave(): Boolean {
        if (mutableUiState.value.bundleName.isBlank()) return false
        mutableUiState.update { it.copy(isLeaveDialogOpen = true) }
        return true
    }

    /** 나가기 확인 팝업의 [취소]나 바깥, 이름 유지 */
    fun dismissLeaveDialog() {
        mutableUiState.update { it.copy(isLeaveDialogOpen = false) }
    }
}
