package com.itdam.app.feature.questionnaire

import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeMedicationBundleRepository
import com.itdam.app.data.fake.FakeMedicationStore
import com.itdam.app.data.fake.FakeQuestionnaireRepository
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.rule.QuestionnaireStatusLoader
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
}
