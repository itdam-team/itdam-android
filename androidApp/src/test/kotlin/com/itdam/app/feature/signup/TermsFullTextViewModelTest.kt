package com.itdam.app.feature.signup

import com.itdam.app.domain.model.ConsentDocumentType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class TermsFullTextViewModelTest {
    private val viewModel = TermsFullTextViewModel(pageUrlOf = { PAGE_URL })

    private fun TestScope.collectEvents(): List<TermsFullTextEvent> {
        val events = mutableListOf<TermsFullTextEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect { events += it } }
        return events
    }

    @Test
    fun open_opensPage() =
        runTest {
            val events = collectEvents()

            viewModel.open(ConsentDocumentType.TERMS_OF_SERVICE)

            assertEquals(listOf<TermsFullTextEvent>(TermsFullTextEvent.OpenPage(PAGE_URL)), events)
        }

    @Test
    fun repeatedTaps_openPageOnceUntilItIsClosed() =
        runTest {
            val events = collectEvents()

            repeat(3) { viewModel.open(ConsentDocumentType.TERMS_OF_SERVICE) }
            assertEquals(1, events.size)

            viewModel.onPageClosed()
            viewModel.open(ConsentDocumentType.TERMS_OF_SERVICE)
            assertEquals(2, events.size)
        }

    private companion object {
        const val PAGE_URL = "https://example.invalid/terms"
    }
}
