package com.itdam.app.feature.signup

import com.itdam.app.domain.model.ConsentDocumentType
import com.itdam.app.feature.signup.TermsFullTextSheetUiState.Content
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TermsFullTextSheetViewModelTest {
    private val viewModel = TermsFullTextSheetViewModel(pageUrlOf = ::pageUrlOf)

    private val content: Content?
        get() = viewModel.uiState.value?.content

    @Test
    fun open_showsLoadingSheetOfDocument() {
        viewModel.open(ConsentDocumentType.PRIVACY_POLICY, TITLE)

        assertEquals(
            TermsFullTextSheetUiState(title = TITLE, url = pageUrlOf(ConsentDocumentType.PRIVACY_POLICY), content = Content.LOADING),
            viewModel.uiState.value,
        )
    }

    @Test
    fun openWhileSheetIsShown_keepsFirstDocument() {
        viewModel.open(ConsentDocumentType.PRIVACY_POLICY, TITLE)
        viewModel.open(ConsentDocumentType.TERMS_OF_SERVICE, OTHER_TITLE)

        assertEquals(TITLE, viewModel.uiState.value?.title)
    }

    @Test
    fun failedPage_staysFailedWhenItFinishesLoading() {
        viewModel.open(ConsentDocumentType.PRIVACY_POLICY, TITLE)
        viewModel.onPageFailed()
        viewModel.onPageLoaded()

        assertEquals(Content.LOAD_FAILED, content)
    }

    @Test
    fun retry_loadsPageAgain() {
        viewModel.open(ConsentDocumentType.PRIVACY_POLICY, TITLE)
        viewModel.onPageFailed()

        viewModel.retry()
        assertEquals(Content.LOADING, content)

        viewModel.onPageLoaded()
        assertEquals(Content.LOADED, content)
    }

    @Test
    fun lateResultAfterClose_doesNotOpenSheet() {
        viewModel.open(ConsentDocumentType.PRIVACY_POLICY, TITLE)
        viewModel.close()

        viewModel.onPageLoaded()
        viewModel.onPageFailed()

        assertNull(viewModel.uiState.value)
    }

    private companion object {
        const val TITLE = "개인정보 처리방침"
        const val OTHER_TITLE = "서비스 이용약관"

        fun pageUrlOf(type: ConsentDocumentType): String = "https://example.invalid/${type.name}"
    }
}
