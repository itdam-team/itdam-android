package com.itdam.app.feature.signup

import com.itdam.app.domain.model.ConsentDocumentType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class TermsFullTextViewModelTest {
    private val viewModel =
        TermsFullTextViewModel(pageUrlOf = { type -> PAGE_URL.takeIf { type == ConsentDocumentType.TERMS_OF_SERVICE } })

    private fun TestScope.collectEvents(): List<TermsFullTextEvent> {
        val events = mutableListOf<TermsFullTextEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect { events += it } }
        return events
    }

    @Test
    fun documentWithUrl_opensPage() =
        runTest {
            val events = collectEvents()

            viewModel.open(ConsentDocumentType.TERMS_OF_SERVICE, TITLE)

            assertEquals(listOf<TermsFullTextEvent>(TermsFullTextEvent.OpenPage(PAGE_URL)), events)
            assertNull(viewModel.preparingTitle.value)
        }

    @Test
    fun documentWithoutUrl_showsPreparingSheet() =
        runTest {
            val events = collectEvents()

            viewModel.open(ConsentDocumentType.PRIVACY_POLICY, TITLE)
            assertEquals(TITLE, viewModel.preparingTitle.value)
            assertTrue(events.isEmpty())

            viewModel.close()
            assertNull(viewModel.preparingTitle.value)
        }

    @Test
    fun repeatedTaps_openPageOnceUntilItIsClosed() =
        runTest {
            val events = collectEvents()

            repeat(3) { viewModel.open(ConsentDocumentType.TERMS_OF_SERVICE, TITLE) }
            assertEquals(1, events.size)

            viewModel.onPageClosed()
            viewModel.open(ConsentDocumentType.TERMS_OF_SERVICE, TITLE)
            assertEquals(2, events.size)
        }

    @Test
    fun openWhilePreparingSheetIsShown_isIgnored() =
        runTest {
            val events = collectEvents()

            viewModel.open(ConsentDocumentType.PRIVACY_POLICY, TITLE)
            viewModel.open(ConsentDocumentType.TERMS_OF_SERVICE, OTHER_TITLE)

            assertEquals(TITLE, viewModel.preparingTitle.value)
            assertTrue(events.isEmpty())
        }

    private companion object {
        const val TITLE = "서비스 이용약관"
        const val OTHER_TITLE = "개인정보 처리방침"
        const val PAGE_URL = "https://example.invalid/terms"
    }
}
