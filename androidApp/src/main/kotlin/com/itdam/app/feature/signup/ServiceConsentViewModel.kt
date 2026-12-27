package com.itdam.app.feature.signup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.getOrNull
import com.itdam.app.domain.model.ConsentDocument
import com.itdam.app.domain.model.ConsentSaveResult
import com.itdam.app.domain.model.ServiceConsent
import com.itdam.app.domain.repository.SignupRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 01-02 서비스 이용 동의, 동의 시트 열고 닫기와 동의 줄 체크, [동의하고 시작하기] 저장 처리 */
internal class ServiceConsentViewModel(
    private val signupRepository: SignupRepository,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(ServiceConsentUiState())
    val uiState: StateFlow<ServiceConsentUiState> = mutableUiState.asStateFlow()

    private val eventChannel = Channel<ServiceConsentEvent>(Channel.BUFFERED)
    val events: Flow<ServiceConsentEvent> = eventChannel.receiveAsFlow()

    // 동의를 저장할 때 함께 보낼 문서, 화면에 들어올 때의 버전을 씀
    private var documents: List<ConsentDocument>? = null

    init {
        viewModelScope.launch { loadDocuments() }
    }

    /** [약관 동의하고 시작하기]로 동의 시트를 엶 */
    fun openConsentSheet() {
        mutableUiState.update { it.copy(isConsentSheetOpen = true) }
    }

    /** × 닫기 · 바깥 · 뒤로 가기로 동의 시트를 닫음, 동의는 저장하지 않음, 저장 중에는 닫지 않음 */
    fun closeConsentSheet() {
        if (mutableUiState.value.isSaving) return
        mutableUiState.update { it.copy(isConsentSheetOpen = false) }
    }

    /** 동의 줄 하나의 체크를 바꿈 */
    fun toggleTerm(term: ConsentTerm) {
        updateAgreement { state ->
            val agreed = if (term in state.agreedTerms) state.agreedTerms - term else state.agreedTerms + term
            state.copy(agreedTerms = agreed)
        }
    }

    /** [전체 동의하기], 모두 체크돼 있으면 모두 풀고 아니면 모두 체크 */
    fun toggleAll() {
        updateAgreement { state ->
            state.copy(agreedTerms = if (state.isAllAgreed) emptySet() else ConsentTerm.entries.toSet())
        }
    }

    /** [동의하고 시작하기], 필수 동의를 모두 했을 때만 저장, 저장되면 시트를 닫아 01-03 위나 01-03에서 돌아올 때 남지 않게 함 */
    fun submit() {
        val state = mutableUiState.value
        if (!state.canSubmit) return
        mutableUiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val event = save(state.consent)
            mutableUiState.update {
                it.copy(
                    isSaving = false,
                    isConsentSheetOpen = it.isConsentSheetOpen && event != ServiceConsentEvent.Saved,
                    // 바뀐 약관에 동의한 것으로 남지 않도록 처음부터 다시 체크
                    agreedTerms = if (event == ServiceConsentEvent.DocumentsChanged) emptySet() else it.agreedTerms,
                )
            }
            eventChannel.send(event)
        }
    }

    // 화면의 체크와 서버에 저장된 동의가 달라지지 않도록, 저장이 끝날 때까지 체크를 바꾸지 않음
    private fun updateAgreement(change: (ServiceConsentUiState) -> ServiceConsentUiState) {
        mutableUiState.update { state -> if (state.isSaving) state else change(state) }
    }

    private suspend fun save(consent: ServiceConsent): ServiceConsentEvent {
        // 화면에 들어올 때 불러오지 못했으면 다시 불러옴
        val agreedDocuments = documents ?: loadDocuments() ?: return ServiceConsentEvent.SaveFailed
        return when (signupRepository.saveConsent(consent, agreedDocuments).getOrNull()) {
            ConsentSaveResult.SAVED -> {
                ServiceConsentEvent.Saved
            }

            ConsentSaveResult.DOCUMENTS_CHANGED -> {
                documents = null
                loadDocuments()
                ServiceConsentEvent.DocumentsChanged
            }

            null -> {
                ServiceConsentEvent.SaveFailed
            }
        }
    }

    private suspend fun loadDocuments(): List<ConsentDocument>? =
        signupRepository.getConsentDocuments().getOrNull()?.also { documents = it }
}
