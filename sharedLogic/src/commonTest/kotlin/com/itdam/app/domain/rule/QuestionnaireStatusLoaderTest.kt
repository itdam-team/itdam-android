package com.itdam.app.domain.rule

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeMedicationBundleRepository
import com.itdam.app.data.fake.FakeMedicationStore
import com.itdam.app.data.fake.FakeQuestionnaireRepository
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.model.QuestionnaireItemStatus
import com.itdam.app.domain.repository.MedicationBundleRepository
import com.itdam.app.domain.repository.QuestionnaireRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant

class QuestionnaireStatusLoaderTest {
    private val store = FakeMedicationStore(FixedTimeProvider(Instant.parse("2026-12-22T01:00:00Z")))
    private val questionnaire = FakeQuestionnaireRepository(store)
    private val bundles = FakeMedicationBundleRepository(store)
    private val loader = QuestionnaireStatusLoader(questionnaire, bundles)

    @Test
    fun yesWithBundles_isCompleted() =
        runTest {
            questionnaire.saveCurrentMedicationAnswer(PresenceAnswer.YES)

            assertEquals(QuestionnaireItemStatus.COMPLETED, currentMedicationStatus())
        }

    @Test
    fun yesWithoutBundles_isUnanswered() =
        runTest {
            questionnaire.saveCurrentMedicationAnswer(PresenceAnswer.YES)
            deleteAllBundles()

            assertEquals(QuestionnaireItemStatus.UNANSWERED, currentMedicationStatus())
        }

    @Test
    fun noAndSkipped_withoutBundles_keepTheirStatus() =
        runTest {
            deleteAllBundles()

            questionnaire.saveCurrentMedicationAnswer(PresenceAnswer.NO)
            assertEquals(QuestionnaireItemStatus.COMPLETED, currentMedicationStatus())

            questionnaire.saveCurrentMedicationAnswer(PresenceAnswer.SKIPPED)
            assertEquals(QuestionnaireItemStatus.SKIPPED, currentMedicationStatus())
        }

    @Test
    fun otherItems_areNotChanged() =
        runTest {
            questionnaire.saveDiagnosedDiseases(PresenceAnswer.NO, emptyList())
            questionnaire.saveCurrentMedicationAnswer(PresenceAnswer.YES)
            deleteAllBundles()

            val statuses = loader.load().getOrNull().orEmpty()

            assertEquals(QuestionnaireItemStatus.COMPLETED, statuses[QuestionnaireItem.DIAGNOSED_DISEASE])
            assertEquals(QuestionnaireItemStatus.UNANSWERED, statuses[QuestionnaireItem.DRUG_REACTION])
        }

    @Test
    fun bundles_areLoadedOnlyWhenCurrentMedicationIsCompleted() =
        runTest {
            val failingLoader = QuestionnaireStatusLoader(questionnaire, BundlesFailingRepository(bundles))
            assertIs<ApiResult.Success<*>>(failingLoader.load())

            questionnaire.saveCurrentMedicationAnswer(PresenceAnswer.YES)
            assertIs<ApiResult.NetworkError>(failingLoader.load())
        }

    @Test
    fun answerFailure_isReturned() =
        runTest {
            questionnaire.saveCurrentMedicationAnswer(PresenceAnswer.YES)
            val failingLoader = QuestionnaireStatusLoader(AnswerFailingRepository(questionnaire), bundles)

            assertIs<ApiResult.NetworkError>(failingLoader.load())
        }

    private suspend fun currentMedicationStatus(): QuestionnaireItemStatus? =
        loader.load().getOrNull()?.get(QuestionnaireItem.CURRENT_MEDICATION)

    private suspend fun deleteAllBundles() {
        bundles
            .getBundles()
            .getOrNull()
            .orEmpty()
            .forEach { bundles.deleteBundle(it.id) }
    }

    private class BundlesFailingRepository(
        repository: MedicationBundleRepository,
    ) : MedicationBundleRepository by repository {
        override suspend fun getBundles(): ApiResult<List<MedicationBundle>> = ApiResult.NetworkError(IllegalStateException())
    }

    private class AnswerFailingRepository(
        repository: QuestionnaireRepository,
    ) : QuestionnaireRepository by repository {
        override suspend fun getCurrentMedicationAnswer(): ApiResult<PresenceAnswer> = ApiResult.NetworkError(IllegalStateException())
    }
}
