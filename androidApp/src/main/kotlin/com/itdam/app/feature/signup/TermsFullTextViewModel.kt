package com.itdam.app.feature.signup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.itdam.app.core.result.getOrNull
import com.itdam.app.domain.model.ConsentDocument
import com.itdam.app.domain.model.ConsentDocumentType
import com.itdam.app.domain.repository.SignupRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** 약관 · 방침 전문 열기, 01-01 약관 링크 · 01-02 동의 줄 화살표 · 06-01 약관 줄에서 사용 */
internal class TermsFullTextViewModel(
    private val signupRepository: SignupRepository,
) : ViewModel() {
    private val mutablePreparingTitle = MutableStateFlow<String?>(null)

    /** 전문 주소가 아직 없는 문서의 제목, 있으면 준비 중 시트를 엶 */
    val preparingTitle: StateFlow<String?> = mutablePreparingTitle.asStateFlow()

    private val eventChannel = Channel<TermsFullTextEvent>(Channel.BUFFERED)
    val events: Flow<TermsFullTextEvent> = eventChannel.receiveAsFlow()

    private var documents: List<ConsentDocument>? = null
    private var loadJob: Job = load()
    private var openJob: Job? = null

    /** 약관이 바뀌었을 때 문서를 다시 불러옴 */
    fun reload() {
        documents = null
        loadJob = load()
    }

    /** [type] 문서의 전문을 엶, 화면에 들어올 때 불러오지 못했으면 다시 불러옴, 여는 중에 다시 누르면 무시 */
    fun open(
        type: ConsentDocumentType,
        title: String,
    ) {
        if (openJob?.isActive == true) return
        openJob =
            viewModelScope.launch {
                loadJob.join()
                if (documents == null) load().join()
                val loaded = documents
                val url = loaded?.firstOrNull { it.type == type }?.url
                when {
                    loaded == null -> eventChannel.send(TermsFullTextEvent.LoadFailed)
                    url != null -> eventChannel.send(TermsFullTextEvent.OpenPage(url))
                    else -> mutablePreparingTitle.value = title
                }
            }
    }

    /** 준비 중 시트를 닫음 */
    fun closePreparing() {
        mutablePreparingTitle.value = null
    }

    private fun load(): Job = viewModelScope.launch { documents = signupRepository.getConsentDocuments().getOrNull() }
}

/** 약관 · 방침 전문을 열 때 화면에 한 번만 전하는 일 */
internal sealed interface TermsFullTextEvent {
    /** 전문 페이지를 브라우저로 엶 */
    data class OpenPage(
        val url: String,
    ) : TermsFullTextEvent

    /** 문서를 불러오지 못해 토스트 표시 */
    data object LoadFailed : TermsFullTextEvent
}
