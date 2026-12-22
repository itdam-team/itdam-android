package com.itdam.app.feature.medication

import androidx.lifecycle.ViewModel
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.rule.MedicationLimits
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** 04-04 무슨 약인가요?, 묶음 이름 입력과 04-05에서 저장하고 돌아온 약봉투 모으기 */
internal class MedicationRegisterViewModel : ViewModel() {
    private val mutableUiState = MutableStateFlow(MedicationRegisterUiState())
    val uiState: StateFlow<MedicationRegisterUiState> = mutableUiState.asStateFlow()

    /**
     * 사진에서 읽어 04-05에 넘길 약봉투, 04-05를 떠나면 비움
     * 건강정보라 화면 이동 값이나 파일에 담지 않고 메모리로만 넘김
     */
    var capturedEnvelope: CapturedEnvelope? = null
        private set

    /** 약봉투 촬영에서 글자를 읽음 */
    fun holdEnvelope(envelope: CapturedEnvelope) {
        capturedEnvelope = envelope
    }

    /** 04-05를 떠나 더 쓰지 않음 */
    fun releaseEnvelope() {
        capturedEnvelope = null
    }

    /** 묶음 이름 칸 입력, 최대 글자 수를 넘는 글자는 받지 않음 */
    fun changeBundleName(name: String) {
        mutableUiState.update { it.copy(bundleName = name.take(MedicationLimits.BUNDLE_NAME_MAX_LENGTH)) }
    }

    /** 04-05에서 약봉투를 저장함, 저장된 묶음을 그대로 카드로 쌓고 이름 칸을 비움 */
    fun onBundleSaved(bundle: MedicationBundle) {
        mutableUiState.update { it.copy(bundleName = "", savedBundles = it.savedBundles + bundle) }
    }

    /** 카드의 연필로 들어간 04-05에서 고쳐 저장함, 그 카드만 바꾸고 적던 이름은 그대로 */
    fun onBundleUpdated(bundle: MedicationBundle) {
        mutableUiState.update { state ->
            state.copy(savedBundles = state.savedBundles.map { if (it.id == bundle.id) bundle else it })
        }
    }

    /** 카드의 연필로 들어간 04-05에서 삭제함, 그 카드를 없앰 */
    fun onBundleDeleted(bundleId: String) {
        mutableUiState.update { state -> state.copy(savedBundles = state.savedBundles.filterNot { it.id == bundleId }) }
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
