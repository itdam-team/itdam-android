package com.itdam.app.feature.signup

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.ConsentDocument
import com.itdam.app.domain.model.ConsentDocumentType
import com.itdam.app.domain.model.ConsentSaveResult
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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ServiceConsentViewModelTest {
    private val repository = RecordingSignupRepository().apply { documents = ApiResult.Success(firstDocuments) }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun agreedViewModel() =
        ServiceConsentViewModel(repository).apply {
            openConsentSheet()
            toggleAll()
        }

    private fun TestScope.collectEvents(viewModel: ServiceConsentViewModel): List<ServiceConsentEvent> {
        val events = mutableListOf<ServiceConsentEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect { events += it } }
        return events
    }

    @Test
    fun consent_isSavedWithDocumentsShownOnEntry() =
        runTest {
            val viewModel = agreedViewModel()
            val events = collectEvents(viewModel)
            // 화면에 들어온 뒤 서버의 문서가 바뀌어도 보여 준 문서로 저장을 요청
            repository.documents = ApiResult.Success(changedDocuments)

            viewModel.submit()

            assertEquals(listOf(firstDocuments), repository.savedDocuments)
            assertEquals(listOf<ServiceConsentEvent>(ServiceConsentEvent.Saved), events)
            assertFalse(viewModel.uiState.value.isConsentSheetOpen)
        }

    @Test
    fun changedDocuments_requireAgreeingAgain() =
        runTest {
            val viewModel = agreedViewModel()
            val events = collectEvents(viewModel)
            repository.documents = ApiResult.Success(changedDocuments)
            repository.saveResult = ApiResult.Success(ConsentSaveResult.DOCUMENTS_CHANGED)

            viewModel.submit()

            val state = viewModel.uiState.value
            assertEquals(listOf<ServiceConsentEvent>(ServiceConsentEvent.DocumentsChanged), events)
            assertTrue(state.agreedTerms.isEmpty())
            assertTrue(state.isConsentSheetOpen)
            assertFalse(state.isSaving)

            // 다시 체크하면 새 문서로 저장
            repository.saveResult = ApiResult.Success(ConsentSaveResult.SAVED)
            viewModel.toggleAll()
            viewModel.submit()
            assertEquals(listOf(firstDocuments, changedDocuments), repository.savedDocuments)
            assertEquals(ServiceConsentEvent.Saved, events.last())
        }

    @Test
    fun documentsNotLoadedOnEntry_areLoadedWhenSaving() =
        runTest {
            repository.documents = ApiResult.NetworkError(IllegalStateException())
            val viewModel = agreedViewModel()
            val events = collectEvents(viewModel)

            viewModel.submit()
            assertEquals(listOf<ServiceConsentEvent>(ServiceConsentEvent.SaveFailed), events)
            assertTrue(repository.savedDocuments.isEmpty())
            assertTrue(viewModel.uiState.value.isAllAgreed)

            repository.documents = ApiResult.Success(firstDocuments)
            viewModel.submit()
            assertEquals(listOf(firstDocuments), repository.savedDocuments)
            assertEquals(ServiceConsentEvent.Saved, events.last())
        }

    @Test
    fun failedSave_keepsChecksAndSheet() =
        runTest {
            val viewModel = agreedViewModel()
            val events = collectEvents(viewModel)
            repository.saveResult = ApiResult.NetworkError(IllegalStateException())

            viewModel.submit()

            assertEquals(listOf<ServiceConsentEvent>(ServiceConsentEvent.SaveFailed), events)
            assertTrue(viewModel.uiState.value.isAllAgreed)
            assertTrue(viewModel.uiState.value.isConsentSheetOpen)
        }

    @Test
    fun checksWhileSaving_areIgnored() =
        runTest {
            val viewModel = agreedViewModel()
            val response = CompletableDeferred<Unit>()
            repository.beforeResult = { response.await() }
            repository.saveResult = ApiResult.NetworkError(IllegalStateException())

            viewModel.submit()
            viewModel.toggleTerm(ConsentTerm.HEALTH_INFORMATION)
            viewModel.toggleAll()
            assertTrue(viewModel.uiState.value.isAllAgreed)

            // 저장에 실패하면 다시 바꿀 수 있음
            response.complete(Unit)
            viewModel.toggleTerm(ConsentTerm.HEALTH_INFORMATION)
            assertFalse(viewModel.uiState.value.isAllAgreed)
        }

    private companion object {
        val firstDocuments = documentsOf(version = "1.0")
        val changedDocuments = documentsOf(version = "2.0")

        fun documentsOf(version: String) = ConsentDocumentType.entries.map { ConsentDocument(type = it, version = version, url = null) }
    }
}
