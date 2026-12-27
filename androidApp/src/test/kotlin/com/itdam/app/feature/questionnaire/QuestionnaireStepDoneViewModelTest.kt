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
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class QuestionnaireStepDoneViewModelTest {
    private val store = FakeMedicationStore(FixedTimeProvider(Instant.parse("2026-12-22T01:00:00Z")))
    private val repository = StatusRepository(FakeQuestionnaireRepository(store))
    private val viewModel by lazy {
        QuestionnaireStepDoneViewModel(QuestionnaireStatusLoader(repository, FakeMedicationBundleRepository(store)))
    }

    // 진단받은 병만 마친 상태, 다음 항목은 약 반응
    private val diseaseDone =
        QuestionnaireItem.entries.associateWith { QuestionnaireItemStatus.UNANSWERED } +
            (QuestionnaireItem.DIAGNOSED_DISEASE to QuestionnaireItemStatus.COMPLETED)
    private val drugReactionNext = QuestionnaireStepDoneUiState.Loaded(nextItem = QuestionnaireItem.DRUG_REACTION)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun load() = viewModel.load(QuestionnaireItem.DIAGNOSED_DISEASE)

    @Test
    fun reloadFailure_keepsDoneContent() {
        repository.answer = { ApiResult.Success(diseaseDone) }
        load()
        assertEquals(drugReactionNext, viewModel.uiState.value)

        repository.answer = { ApiResult.NetworkError(IllegalStateException()) }
        load()

        assertEquals(drugReactionNext, viewModel.uiState.value)
    }

    @Test
    fun firstLoadFailure_showsRetryAndRetryLoadsContent() {
        repository.answer = { ApiResult.NetworkError(IllegalStateException()) }
        load()
        assertEquals(QuestionnaireStepDoneUiState.LoadFailed, viewModel.uiState.value)

        repository.answer = { ApiResult.Success(diseaseDone) }
        load()

        assertEquals(drugReactionNext, viewModel.uiState.value)
    }

    @Test
    fun lateResultOfPreviousLoad_isIgnored() {
        val lateAnswer = CompletableDeferred<ApiResult<Map<QuestionnaireItem, QuestionnaireItemStatus>>>()
        repository.answer = { lateAnswer.await() }
        load()

        // 앞의 조회가 끝나기 전에 새로 조회해 약 반응까지 답한 상태를 받음
        repository.answer = { ApiResult.Success(diseaseDone + (QuestionnaireItem.DRUG_REACTION to QuestionnaireItemStatus.SKIPPED)) }
        load()
        val latest = viewModel.uiState.value
        lateAnswer.complete(ApiResult.Success(diseaseDone))

        assertEquals(QuestionnaireStepDoneUiState.Loaded(nextItem = QuestionnaireItem.SURGERY_HOSPITALIZATION), latest)
        assertEquals(latest, viewModel.uiState.value)
    }

    /** 항목 상태 조회의 결과를 테스트마다 [answer]로 바꾸는 저장소 */
    private class StatusRepository(
        delegate: QuestionnaireRepository,
    ) : QuestionnaireRepository by delegate {
        lateinit var answer: suspend () -> ApiResult<Map<QuestionnaireItem, QuestionnaireItemStatus>>

        override suspend fun getItemStatuses(): ApiResult<Map<QuestionnaireItem, QuestionnaireItemStatus>> = answer()
    }
}
