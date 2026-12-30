package com.itdam.app.feature.signup

import androidx.lifecycle.ViewModel
import com.itdam.app.domain.model.ConsentDocumentType
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * 약관 · 방침 전문 열기, 01-01 약관 링크 · 01-02 동의 줄 화살표 · 06-01 약관 줄에서 사용
 * [pageUrlOf]는 문서의 전문 페이지 주소, 페이지가 아직 없으면 null
 */
internal class TermsFullTextViewModel(
    private val pageUrlOf: (ConsentDocumentType) -> String?,
) : ViewModel() {
    private val mutablePreparingTitle = MutableStateFlow<String?>(null)

    /** 전문 페이지가 아직 없음을 알리는 시트의 제목, 시트가 없으면 null */
    val preparingTitle: StateFlow<String?> = mutablePreparingTitle.asStateFlow()

    private val eventChannel = Channel<TermsFullTextEvent>(Channel.BUFFERED)
    val events: Flow<TermsFullTextEvent> = eventChannel.receiveAsFlow()

    // 브라우저가 화면을 덮기 전에 다시 누르면 두 겹으로 열리므로 닫힐 때까지 기억
    private var isPageOpen = false

    /** [type] 문서의 전문을 엶, 시트나 전문 페이지가 열려 있으면 무시 */
    fun open(
        type: ConsentDocumentType,
        title: String,
    ) {
        if (isPageOpen || mutablePreparingTitle.value != null) return
        val url = pageUrlOf(type)
        if (url == null) {
            mutablePreparingTitle.value = title
        } else {
            isPageOpen = true
            eventChannel.trySend(TermsFullTextEvent.OpenPage(url))
        }
    }

    /** 전문 페이지를 닫고 돌아왔거나 열지 못함, 다시 열 수 있게 함 */
    fun onPageClosed() {
        isPageOpen = false
    }

    /** 시트를 닫거나 화면을 떠남 */
    fun close() {
        mutablePreparingTitle.value = null
    }
}

/** 약관 · 방침 전문을 열 때 화면에 한 번만 전하는 일 */
internal sealed interface TermsFullTextEvent {
    /** 전문 페이지를 브라우저로 엶 */
    data class OpenPage(
        val url: String,
    ) : TermsFullTextEvent
}
