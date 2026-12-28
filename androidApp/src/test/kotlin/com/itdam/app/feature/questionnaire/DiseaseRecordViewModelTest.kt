package com.itdam.app.feature.questionnaire

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeAccount
import com.itdam.app.data.fake.FakeMedicationStore
import com.itdam.app.data.fake.FakeQuestionnaireRepository
import com.itdam.app.data.fake.FakeSignupRepository
import com.itdam.app.domain.model.DiseaseRecord
import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.TreatmentStatus
import com.itdam.app.domain.repository.QuestionnaireRepository
import com.itdam.app.domain.rule.QuestionnaireLimits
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
class DiseaseRecordViewModelTest {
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

    // 저장 응답이 늦는 저장소
    private val slowRepository =
        object : QuestionnaireRepository by questionnaire {
            override suspend fun saveDiseaseRecords(records: List<DiseaseRecord>): ApiResult<Unit> = response.await()
        }

    @Test
    fun insertingIntoFullHospitalName_keepsWrittenName() =
        runTest {
            val viewModel = changedViewModel()
            val full = "가".repeat(QuestionnaireLimits.HOSPITAL_NAME_MAX_LENGTH - 1) + "끝"

            listOf(full, "새$full").forEach { viewModel.changeHospitalName(DISEASE_NAME, it) }

            assertEquals(
                full,
                viewModel.uiState.value.records
                    .single()
                    .hospitalName,
            )
        }

    @Test
    fun leavingWhileSaving_isIgnoredUntilItFails() =
        runTest {
            val viewModel = changedViewModel()
            viewModel.save()
            assertTrue(viewModel.uiState.value.isSaving)

            // 참이면 화면에 머묾
            assertTrue(viewModel.requestLeave())
            assertFalse(viewModel.uiState.value.isLeaveDialogOpen)

            response.complete(ApiResult.NetworkError(IllegalStateException()))

            assertEquals(DiseaseRecordEvent.SaveFailed, viewModel.events.first())
            assertTrue(viewModel.requestLeave())
            assertTrue(viewModel.uiState.value.isLeaveDialogOpen)
        }

    @Test
    fun inputWhileSaving_isIgnored() =
        runTest {
            val viewModel = changedViewModel()
            viewModel.save()
            val saving = viewModel.uiState.value
            assertTrue(saving.isSaving)

            viewModel.toggleHospitalUnknown(DISEASE_NAME)
            viewModel.changeHospitalName(DISEASE_NAME, "가상내과")
            viewModel.toggleTreatment(DISEASE_NAME, TreatmentStatus.entries.first())
            viewModel.openPeriodPicker(DISEASE_NAME)
            assertEquals(saving, viewModel.uiState.value)

            response.complete(ApiResult.Success(Unit))

            assertEquals(DiseaseRecordEvent.Saved, viewModel.events.first())
            assertFalse(viewModel.uiState.value.hasChanges)
        }

    @Test
    fun savingWithLeaveDialogOpen_isIgnoredUntilDismissed() =
        runTest {
            val viewModel = changedViewModel()
            viewModel.requestLeave()
            val asking = viewModel.uiState.value
            assertTrue(asking.isLeaveDialogOpen)

            viewModel.save()
            assertEquals(asking, viewModel.uiState.value)

            viewModel.dismissLeaveDialog()
            viewModel.save()

            assertTrue(viewModel.uiState.value.isSaving)
        }

    @Test
    fun hospitalName_isLimited() =
        runTest {
            val viewModel = changedViewModel()

            viewModel.changeHospitalName(DISEASE_NAME, "가".repeat(QuestionnaireLimits.HOSPITAL_NAME_MAX_LENGTH + 1))

            val hospitalName =
                viewModel.uiState.value.records
                    .single()
                    .hospitalName
            assertEquals(QuestionnaireLimits.HOSPITAL_NAME_MAX_LENGTH, hospitalName?.length)
        }

    private suspend fun changedViewModel(): DiseaseRecordViewModel {
        questionnaire.saveDiagnosedDiseases(PresenceAnswer.YES, listOf(DISEASE_NAME))
        return DiseaseRecordViewModel(slowRepository, FakeSignupRepository(FakeAccount()), timeProvider)
            .apply { toggleHospitalUnknown(DISEASE_NAME) }
    }

    private companion object {
        const val DISEASE_NAME = "고혈압"
    }
}
