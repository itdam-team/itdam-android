package com.itdam.app.feature.medication

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.domain.model.InputDraftKey
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.rule.MedicationLimits
import com.itdam.app.domain.rule.limitedInput
import com.itdam.app.feature.draft.InputDraftSaver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 04-04 무슨 약인가요?, 묶음 이름 입력과 04-05에서 저장하고 돌아온 약봉투 모으기 */
internal class MedicationRegisterViewModel(
    private val inputDraftSaver: InputDraftSaver,
) : ViewModel(),
    MedicationRegisterHost {
    private val mutableUiState = MutableStateFlow(MedicationRegisterUiState())
    val uiState: StateFlow<MedicationRegisterUiState> = mutableUiState.asStateFlow()

    override var capturedEnvelope: CapturedEnvelope? = null
        private set

    private var isDraftChecked = false

    /** 화면이 처음 보일 때 한 번, 저장하지 않고 남은 새 약 등록이 있으면 이어서 할지 물음 */
    fun checkDraft() {
        if (isDraftChecked) return
        isDraftChecked = true
        viewModelScope.launch {
            if (inputDraftSaver.getDraft(InputDraftKey.Medication) != null) mutableUiState.update { it.copy(isResumeDialogOpen = true) }
        }
    }

    /** "등록하던 약이 있어요"의 [새로 등록], 적던 내용을 지움 */
    fun startNew() {
        dismissResumeDialog()
        inputDraftSaver.delete(InputDraftKey.Medication)
    }

    /** "등록하던 약이 있어요"의 바깥이나 [이어서 등록], 적던 내용은 그대로 */
    fun dismissResumeDialog() {
        mutableUiState.update { it.copy(isResumeDialogOpen = false) }
    }

    override fun holdEnvelope(envelope: CapturedEnvelope) {
        capturedEnvelope = envelope
    }

    override fun releaseEnvelope() {
        capturedEnvelope = null
    }

    /** 묶음 이름 칸 입력, 최대 글자 수를 넘는 글자는 받지 않음 */
    fun changeBundleName(name: String) {
        mutableUiState.update { it.copy(bundleName = limitedInput(it.bundleName, name, MedicationLimits.BUNDLE_NAME_MAX_LENGTH)) }
    }

    /** 저장된 묶음을 그대로 카드로 쌓고 이름 칸을 비움, 이미 있는 묶음이면 그 카드를 바꿈 */
    override fun onBundleSaved(bundle: MedicationBundle) {
        mutableUiState.update { it.copy(bundleName = "", savedBundles = it.savedBundles.withSaved(bundle)) }
    }

    /** 그 카드만 바꾸고 적던 이름은 그대로 */
    override fun onBundleUpdated(bundle: MedicationBundle) {
        mutableUiState.update { state ->
            state.copy(savedBundles = state.savedBundles.map { if (it.id == bundle.id) bundle else it })
        }
    }

    /** 그 카드를 없앰 */
    override fun onBundleDeleted(bundleId: String) {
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
