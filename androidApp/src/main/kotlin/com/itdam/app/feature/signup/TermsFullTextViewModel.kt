package com.itdam.app.feature.signup

import androidx.lifecycle.ViewModel
import com.itdam.app.domain.model.ConsentDocumentType
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * 약관 · 방침 전문 열기, 01-01 약관 링크 · 01-02 동의 줄 화살표 · 06-01 약관 줄에서 사용
 * [pageUrlOf]는 문서의 전문 페이지 주소
 */
internal class TermsFullTextViewModel(
    private val pageUrlOf: (ConsentDocumentType) -> String,
) : ViewModel() {
    private val eventChannel = Channel<TermsFullTextEvent>(Channel.BUFFERED)
    val events: Flow<TermsFullTextEvent> = eventChannel.receiveAsFlow()

    // 브라우저가 화면을 덮기 전에 다시 누르면 두 겹으로 열리므로 닫힐 때까지 기억
    private var isPageOpen = false

    /** [type] 문서의 전문을 엶, 전문 페이지가 열려 있으면 무시 */
    fun open(type: ConsentDocumentType) {
        if (isPageOpen) return
        isPageOpen = true
        eventChannel.trySend(TermsFullTextEvent.OpenPage(pageUrlOf(type)))
    }

    /** 전문 페이지를 닫고 돌아왔거나 열지 못함, 다시 열 수 있게 함 */
    fun onPageClosed() {
        isPageOpen = false
    }
}

/** 약관 · 방침 전문을 열 때 화면에 한 번만 전하는 일 */
internal sealed interface TermsFullTextEvent {
    /** 전문 페이지를 브라우저로 엶 */
    data class OpenPage(
        val url: String,
    ) : TermsFullTextEvent
}
