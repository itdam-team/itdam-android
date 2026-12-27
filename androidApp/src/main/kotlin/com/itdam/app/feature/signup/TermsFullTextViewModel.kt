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
    private val mutableSheet = MutableStateFlow<TermsFullTextSheet?>(null)

    /** 전문 페이지를 열기 전에 보여 주는 시트, 없으면 null */
    val sheet: StateFlow<TermsFullTextSheet?> = mutableSheet.asStateFlow()

    private val eventChannel = Channel<TermsFullTextEvent>(Channel.BUFFERED)
    val events: Flow<TermsFullTextEvent> = eventChannel.receiveAsFlow()

    private var documents: List<ConsentDocument>? = null
    private var loadJob: Job = load()
    private var openJob: Job? = null

    // 브라우저가 화면을 덮기 전에 다시 누르면 두 겹으로 열리므로 닫힐 때까지 기억
    private var isPageOpen = false

    /** 약관이 바뀌었을 때 문서를 다시 불러옴 */
    fun reload() {
        documents = null
        loadJob = load()
    }

    /** [type] 문서의 전문을 엶, 문서를 아직 불러오지 못했으면 시트를 먼저 열고 기다림, 시트나 전문 페이지가 열려 있으면 무시 */
    fun open(
        type: ConsentDocumentType,
        title: String,
    ) {
        if (isPageOpen || mutableSheet.value != null) return
        val loaded = documents
        if (loaded != null) showFullText(loaded, type, title) else loadAndShow(type, title)
    }

    /** 불러오기에 실패한 시트의 [다시 시도] */
    fun retry() {
        val failed = mutableSheet.value?.takeIf { it.content == TermsFullTextSheet.Content.LOAD_FAILED } ?: return
        loadAndShow(failed.type, failed.title)
    }

    /** 전문 페이지를 닫고 돌아왔거나 열지 못함, 다시 열 수 있게 함 */
    fun onPageClosed() {
        isPageOpen = false
    }

    /** 시트를 닫거나 화면을 떠남, 기다리던 전문은 응답이 늦게 와도 열지 않음 */
    fun close() {
        openJob?.cancel()
        mutableSheet.value = null
    }

    private fun loadAndShow(
        type: ConsentDocumentType,
        title: String,
    ) {
        mutableSheet.value = TermsFullTextSheet(type, title, TermsFullTextSheet.Content.LOADING)
        // 이미 불러오는 중이면 그 결과를 기다림
        if (!loadJob.isActive) loadJob = load()
        openJob =
            viewModelScope.launch {
                loadJob.join()
                showFullText(documents, type, title)
            }
    }

    private fun showFullText(
        loaded: List<ConsentDocument>?,
        type: ConsentDocumentType,
        title: String,
    ) {
        val url = loaded?.firstOrNull { it.type == type }?.url
        if (url != null) {
            mutableSheet.value = null
            isPageOpen = true
            eventChannel.trySend(TermsFullTextEvent.OpenPage(url))
            return
        }
        val content = if (loaded == null) TermsFullTextSheet.Content.LOAD_FAILED else TermsFullTextSheet.Content.PREPARING
        mutableSheet.value = TermsFullTextSheet(type, title, content)
    }

    private fun load(): Job = viewModelScope.launch { documents = signupRepository.getConsentDocuments().getOrNull() }
}

/** 전문 페이지를 열기 전에 보여 주는 시트 */
internal data class TermsFullTextSheet(
    val type: ConsentDocumentType,
    val title: String,
    val content: Content,
) {
    enum class Content {
        /** 문서를 불러오는 중 */
        LOADING,

        /** 문서를 불러오지 못함 */
        LOAD_FAILED,

        /** 전문 주소가 아직 없음 */
        PREPARING,
    }
}

/** 약관 · 방침 전문을 열 때 화면에 한 번만 전하는 일 */
internal sealed interface TermsFullTextEvent {
    /** 전문 페이지를 브라우저로 엶 */
    data class OpenPage(
        val url: String,
    ) : TermsFullTextEvent
}
