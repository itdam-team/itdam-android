package com.itdam.app.feature.signup

import androidx.lifecycle.ViewModel
import com.itdam.app.domain.model.ConsentDocumentType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * 약관 · 방침 전문 시트의 상태, 01-01 약관 링크 · 06-01 약관 줄에서 사용
 * [pageUrlOf]는 문서의 전문 페이지 주소
 */
internal class TermsFullTextSheetViewModel(
    private val pageUrlOf: (ConsentDocumentType) -> String,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow<TermsFullTextSheetUiState?>(null)

    /** 열린 전문 시트, 닫혀 있으면 null */
    val uiState: StateFlow<TermsFullTextSheetUiState?> = mutableUiState.asStateFlow()

    /** [type] 문서의 전문 시트를 [title] 제목으로 엶, 이미 열려 있으면 무시 */
    fun open(
        type: ConsentDocumentType,
        title: String,
    ) {
        mutableUiState.update { opened -> opened ?: TermsFullTextSheetUiState(title = title, url = pageUrlOf(type)) }
    }

    /** 페이지를 다 불러옴, 실패한 페이지도 끝났다고 알려 오므로 불러오는 중일 때만 반영 */
    fun onPageLoaded() {
        changeContent(from = TermsFullTextSheetUiState.Content.LOADING, to = TermsFullTextSheetUiState.Content.LOADED)
    }

    /** 페이지를 불러오지 못함 */
    fun onPageFailed() {
        mutableUiState.update { it?.copy(content = TermsFullTextSheetUiState.Content.LOAD_FAILED) }
    }

    /** [다시 시도], 페이지를 처음부터 다시 불러옴 */
    fun retry() {
        changeContent(from = TermsFullTextSheetUiState.Content.LOAD_FAILED, to = TermsFullTextSheetUiState.Content.LOADING)
    }

    /** 시트를 닫거나 화면을 떠남 */
    fun close() {
        mutableUiState.value = null
    }

    private fun changeContent(
        from: TermsFullTextSheetUiState.Content,
        to: TermsFullTextSheetUiState.Content,
    ) {
        mutableUiState.update { opened -> if (opened?.content == from) opened.copy(content = to) else opened }
    }
}

/** 열린 전문 시트의 제목 · 페이지 주소와 지금 보여 줄 내용 */
internal data class TermsFullTextSheetUiState(
    val title: String,
    val url: String,
    val content: Content = Content.LOADING,
) {
    enum class Content { LOADING, LOADED, LOAD_FAILED }
}
