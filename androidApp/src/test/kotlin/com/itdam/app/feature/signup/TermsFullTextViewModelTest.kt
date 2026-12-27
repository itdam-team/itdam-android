package com.itdam.app.feature.signup

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.ConsentDocument
import com.itdam.app.domain.model.ConsentDocumentType
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class TermsFullTextViewModelTest {
    private val repository = RecordingSignupRepository().apply { documents = ApiResult.Success(listOf(terms, privacy)) }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.collectEvents(viewModel: TermsFullTextViewModel): List<TermsFullTextEvent> {
        val events = mutableListOf<TermsFullTextEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect { events += it } }
        return events
    }

    @Test
    fun documentWithUrl_opensPage() =
        runTest {
            val viewModel = TermsFullTextViewModel(repository)
            val events = collectEvents(viewModel)

            viewModel.open(ConsentDocumentType.TERMS_OF_SERVICE, TITLE)

            assertEquals(listOf<TermsFullTextEvent>(TermsFullTextEvent.OpenPage(TERMS_URL)), events)
            assertNull(viewModel.sheet.value)
            // 화면에 들어올 때 불러온 문서를 다시 씀
            assertEquals(1, repository.documentRequestCount)
        }

    @Test
    fun documentWithoutUrl_showsPreparingSheet() =
        runTest {
            val viewModel = TermsFullTextViewModel(repository)
            val events = collectEvents(viewModel)

            viewModel.open(ConsentDocumentType.PRIVACY_POLICY, TITLE)
            assertEquals(sheet(ConsentDocumentType.PRIVACY_POLICY, TermsFullTextSheet.Content.PREPARING), viewModel.sheet.value)
            assertTrue(events.isEmpty())

            viewModel.close()
            assertNull(viewModel.sheet.value)
        }

    @Test
    fun failedLoad_showsRetryInSheet() =
        runTest {
            repository.documents = ApiResult.NetworkError(IllegalStateException())
            val viewModel = TermsFullTextViewModel(repository)
            val events = collectEvents(viewModel)

            viewModel.open(ConsentDocumentType.TERMS_OF_SERVICE, TITLE)
            assertEquals(sheet(ConsentDocumentType.TERMS_OF_SERVICE, TermsFullTextSheet.Content.LOAD_FAILED), viewModel.sheet.value)
            assertTrue(events.isEmpty())

            repository.documents = ApiResult.Success(listOf(terms, privacy))
            viewModel.retry()
            assertNull(viewModel.sheet.value)
            assertEquals(listOf<TermsFullTextEvent>(TermsFullTextEvent.OpenPage(TERMS_URL)), events)
        }

    @Test
    fun reload_opensChangedPage() =
        runTest {
            val viewModel = TermsFullTextViewModel(repository)
            val events = collectEvents(viewModel)
            repository.documents = ApiResult.Success(listOf(terms.copy(url = CHANGED_URL)))

            viewModel.reload()
            viewModel.open(ConsentDocumentType.TERMS_OF_SERVICE, TITLE)

            assertEquals(listOf<TermsFullTextEvent>(TermsFullTextEvent.OpenPage(CHANGED_URL)), events)
        }

    @Test
    fun slowDocuments_showLoadingSheetThenOpenPage() =
        runTest {
            val response = CompletableDeferred<Unit>()
            repository.beforeResult = { response.await() }
            val viewModel = TermsFullTextViewModel(repository)
            val events = collectEvents(viewModel)

            viewModel.open(ConsentDocumentType.TERMS_OF_SERVICE, TITLE)
            assertEquals(sheet(ConsentDocumentType.TERMS_OF_SERVICE, TermsFullTextSheet.Content.LOADING), viewModel.sheet.value)

            response.complete(Unit)
            assertNull(viewModel.sheet.value)
            assertEquals(listOf<TermsFullTextEvent>(TermsFullTextEvent.OpenPage(TERMS_URL)), events)
            // 화면에 들어올 때 시작한 조회를 기다리고 다시 요청하지 않음
            assertEquals(1, repository.documentRequestCount)
        }

    @Test
    fun closedWhileLoading_ignoresLateResponse() =
        runTest {
            val response = CompletableDeferred<Unit>()
            repository.beforeResult = { response.await() }
            val viewModel = TermsFullTextViewModel(repository)
            val events = collectEvents(viewModel)

            viewModel.open(ConsentDocumentType.TERMS_OF_SERVICE, TITLE)
            viewModel.close()
            response.complete(Unit)

            assertNull(viewModel.sheet.value)
            assertTrue(events.isEmpty())

            // 늦게 온 문서는 다음에 누를 때 씀
            viewModel.open(ConsentDocumentType.TERMS_OF_SERVICE, TITLE)
            assertEquals(listOf<TermsFullTextEvent>(TermsFullTextEvent.OpenPage(TERMS_URL)), events)
            assertEquals(1, repository.documentRequestCount)
        }

    @Test
    fun repeatedTaps_openPageOnceUntilItIsClosed() =
        runTest {
            val viewModel = TermsFullTextViewModel(repository)
            val events = collectEvents(viewModel)

            repeat(3) { viewModel.open(ConsentDocumentType.TERMS_OF_SERVICE, TITLE) }
            assertEquals(1, events.size)

            viewModel.onPageClosed()
            viewModel.open(ConsentDocumentType.TERMS_OF_SERVICE, TITLE)
            assertEquals(2, events.size)
        }

    private fun sheet(
        type: ConsentDocumentType,
        content: TermsFullTextSheet.Content,
    ) = TermsFullTextSheet(type, TITLE, content)

    private companion object {
        const val TITLE = "서비스 이용약관"
        const val TERMS_URL = "https://example.invalid/terms"
        const val CHANGED_URL = "https://example.invalid/terms-2"
        val terms = ConsentDocument(ConsentDocumentType.TERMS_OF_SERVICE, version = "1.0", url = TERMS_URL)
        val privacy = ConsentDocument(ConsentDocumentType.PRIVACY_POLICY, version = "1.0", url = null)
    }
}
