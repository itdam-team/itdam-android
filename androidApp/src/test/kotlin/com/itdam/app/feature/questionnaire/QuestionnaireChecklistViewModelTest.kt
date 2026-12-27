package com.itdam.app.feature.questionnaire

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeMedicationBundleRepository
import com.itdam.app.data.fake.FakeMedicationStore
import com.itdam.app.data.fake.FakeQuestionnaireRepository
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.model.QuestionnaireItemStatus
import com.itdam.app.domain.repository.QuestionnaireRepository
import com.itdam.app.domain.rule.QuestionnaireStatusLoader
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class QuestionnaireChecklistViewModelTest {
    private val store = FakeMedicationStore(FixedTimeProvider(Instant.parse("2026-12-22T01:00:00Z")))
    private val questionnaire = FakeQuestionnaireRepository(store)
    private val viewModel by lazy {
        QuestionnaireChecklistViewModel(QuestionnaireStatusLoader(questionnaire, FakeMedicationBundleRepository(store)))
    }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun loaded() = assertIs<QuestionnaireChecklistUiState.Loaded>(viewModel.uiState.value)

    @Test
    fun duringSignup_showsEveryItem() {
        viewModel.load(isAfterSignup = false)

        assertEquals(QuestionnaireItem.entries, loaded().items)
    }

    @Test
    fun afterSignup_hidesCurrentMedicationAndIgnoresItsStatus() =
        runTest {
            (QuestionnaireItem.entries - QuestionnaireItem.CURRENT_MEDICATION).forEach { questionnaire.skipItem(it) }

            viewModel.load(isAfterSignup = true)
            assertEquals(QuestionnaireItem.entries - QuestionnaireItem.CURRENT_MEDICATION, loaded().items)
            assertFalse(loaded().hasUnanswered)

            // 가입 중에는 답하지 않은 지금 먹는 약도 셈
            viewModel.load(isAfterSignup = false)
            assertTrue(loaded().hasUnanswered)
        }

    @Test
    fun reloadFailure_keepsLoadedList() {
        val repository = StatusRepository()
        val viewModel = viewModel(repository)
        viewModel.load(isAfterSignup = false)
        val beforeFailure = assertIs<QuestionnaireChecklistUiState.Loaded>(viewModel.uiState.value)

        repository.answer = { ApiResult.NetworkError(IllegalStateException()) }
        viewModel.load(isAfterSignup = false)

        assertEquals(beforeFailure, viewModel.uiState.value)
    }

    @Test
    fun firstLoadFailure_showsRetryAndRetryLoadsList() {
        val repository = StatusRepository()
        repository.answer = { ApiResult.NetworkError(IllegalStateException()) }
        val viewModel = viewModel(repository)

        viewModel.load(isAfterSignup = false)
        assertEquals(QuestionnaireChecklistUiState.LoadFailed, viewModel.uiState.value)

        repository.answer = { ApiResult.Success(unanswered) }
        viewModel.load(isAfterSignup = false)
        assertIs<QuestionnaireChecklistUiState.Loaded>(viewModel.uiState.value)
    }

    @Test
    fun lateResultOfPreviousLoad_isIgnored() {
        val repository = StatusRepository()
        val viewModel = viewModel(repository)
        val lateAnswer = CompletableDeferred<ApiResult<Map<QuestionnaireItem, QuestionnaireItemStatus>>>()
        repository.answer = { lateAnswer.await() }
        viewModel.load(isAfterSignup = false)

        // 앞의 조회가 끝나기 전에 새로 조회해 건너뜀으로 바뀐 상태를 받음
        val skipped = unanswered + (QuestionnaireItem.DRUG_REACTION to QuestionnaireItemStatus.SKIPPED)
        repository.answer = { ApiResult.Success(skipped) }
        viewModel.load(isAfterSignup = false)
        lateAnswer.complete(ApiResult.Success(unanswered))

        val state = assertIs<QuestionnaireChecklistUiState.Loaded>(viewModel.uiState.value)
        assertEquals(QuestionnaireItemStatus.SKIPPED, state.statusOf(QuestionnaireItem.DRUG_REACTION))
    }

    private val unanswered = QuestionnaireItem.entries.associateWith { QuestionnaireItemStatus.UNANSWERED }

    private fun viewModel(repository: QuestionnaireRepository) =
        QuestionnaireChecklistViewModel(QuestionnaireStatusLoader(repository, FakeMedicationBundleRepository(store)))

    /** 항목 상태 조회의 결과를 테스트마다 [answer]로 바꾸는 저장소 */
    private inner class StatusRepository : QuestionnaireRepository by questionnaire {
        var answer: suspend () -> ApiResult<Map<QuestionnaireItem, QuestionnaireItemStatus>> = { ApiResult.Success(unanswered) }

        override suspend fun getItemStatuses(): ApiResult<Map<QuestionnaireItem, QuestionnaireItemStatus>> = answer()
    }
}
