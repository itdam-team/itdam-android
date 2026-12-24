package com.itdam.app.feature.questionnaire

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeMedicationBundleRepository
import com.itdam.app.data.fake.FakeMedicationStore
import com.itdam.app.data.fake.FakeQuestionnaireRepository
import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.repository.QuestionnaireRepository
import com.itdam.app.domain.rule.QuestionnaireStatusLoader
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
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
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class DiagnosedDiseaseViewModelTest {
    private val timeProvider = FixedTimeProvider(Instant.parse("2026-12-22T01:00:00Z"))
    private val store = FakeMedicationStore(timeProvider)
    private val questionnaire = FakeQuestionnaireRepository(store)
    private val response = CompletableDeferred<ApiResult<Unit>>()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // 저장과 건너뛰기의 응답이 늦는 저장소
    private val slowRepository =
        object : QuestionnaireRepository by questionnaire {
            override suspend fun saveDiagnosedDiseases(
                presence: PresenceAnswer,
                diseaseNames: List<String>,
            ): ApiResult<Unit> = response.await()

            override suspend fun skipItem(item: QuestionnaireItem): ApiResult<Unit> = response.await()
        }

    private fun changedViewModel() =
        DiagnosedDiseaseViewModel(slowRepository, QuestionnaireStatusLoader(questionnaire, FakeMedicationBundleRepository(store)))
            .apply {
                start()
                selectPresence(PresenceAnswer.NO)
            }

    @Test
    fun leavingWhileSavingOrSkipping_isIgnoredUntilItFails() =
        runTest {
            val saving = changedViewModel().apply { goNext() }
            val skipping = changedViewModel().apply { skip() }

            listOf(saving, skipping).forEach { viewModel ->
                assertTrue(viewModel.uiState.value.isSaving)
                // 참이면 화면에 머묾
                assertTrue(viewModel.requestLeave())
                assertFalse(viewModel.uiState.value.isLeaveDialogOpen)
            }

            response.complete(ApiResult.NetworkError(IllegalStateException()))

            listOf(saving, skipping).forEach { viewModel ->
                assertEquals(DiagnosedDiseaseEvent.SaveFailed, viewModel.events.first())
                assertTrue(viewModel.requestLeave())
                assertTrue(viewModel.uiState.value.isLeaveDialogOpen)
            }
        }
}
