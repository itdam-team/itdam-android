package com.itdam.app.feature.medication

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeMedicationBundleRepository
import com.itdam.app.data.fake.FakeMedicationStore
import com.itdam.app.domain.model.Medication
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationInput
import com.itdam.app.domain.repository.MedicationBundleRepository
import com.itdam.app.feature.questionnaire.LoadState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class MedicationListViewModelTest {
    // 앱 기준 시간대로 2026-12-22 10:00, 가상 묶음은 감기약(약 둘, 12월 25일까지) · 고혈압약(약 셋) · 상비약(약 하나)
    private val timeProvider = FixedTimeProvider(Instant.parse("2026-12-22T01:00:00Z"))
    private val repository = FakeMedicationBundleRepository(FakeMedicationStore(timeProvider))

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(repository: MedicationBundleRepository = this.repository) =
        MedicationListViewModel(medicationBundleRepository = repository, timeProvider = timeProvider)

    private val MedicationListViewModel.cold: MedicationBundle
        get() = uiState.value.bundles.first { it.name == "감기약" }

    @Test
    fun open_showsBundlesAndMedicationCount() {
        val state = viewModel().uiState.value

        assertEquals(LoadState.Loaded, state.loadState)
        assertEquals(listOf("감기약", "고혈압약", "상비약"), state.list.current.map { it.name })
        assertEquals(6, state.list.medicationCount)
        assertTrue(state.expandedBundleIds.isEmpty())
    }

    @Test
    fun severalBundles_canBeExpandedTogether() {
        val viewModel = viewModel()
        val ids =
            viewModel.uiState.value.bundles
                .map { it.id }

        viewModel.toggleExpanded(ids[0])
        viewModel.toggleExpanded(ids[1])
        assertEquals(setOf(ids[0], ids[1]), viewModel.uiState.value.expandedBundleIds)

        viewModel.toggleExpanded(ids[0])
        assertEquals(setOf(ids[1]), viewModel.uiState.value.expandedBundleIds)
    }

    @Test
    fun refresh_readsNewBundlesAndToday() {
        val viewModel = viewModel()

        // 감기약이 끝난 다음 날 돌아옴
        timeProvider.instant = Instant.parse("2026-12-26T01:00:00Z")
        viewModel.refresh()

        val state = viewModel.uiState.value
        assertEquals(LocalDate(2026, 12, 26), state.today)
        assertEquals(listOf("감기약"), state.list.ended.map { it.name })
        assertEquals(4, state.list.medicationCount)
    }

    @Test
    fun editMedication_savesOnlyThatOneRightAway() =
        runTest {
            val viewModel = viewModel()
            val target = viewModel.cold.medications.first()

            viewModel.editMedication(viewModel.cold, target.id)
            val editing = assertNotNull(viewModel.uiState.value.editing)
            assertEquals(LocalDate(2026, 12, 19), editing.startDate)
            assertFalse(editing.sheet.isNew)
            viewModel.changeDraft(editing.sheet.draft.copy(dose = "2정"))
            viewModel.confirmMedication()

            assertNull(viewModel.uiState.value.editing)
            assertEquals(listOf("2정", "1정"), viewModel.cold.medications.map { it.dose })
            assertEquals(viewModel.cold, repository.getBundle(viewModel.cold.id).getOrNull())
        }

    @Test
    fun saveFailure_keepsSheetAndInput() =
        runTest {
            val failing =
                object : MedicationBundleRepository by repository {
                    override suspend fun updateMedication(
                        medicationId: String,
                        input: MedicationInput,
                    ): ApiResult<Medication> = ApiResult.NetworkError(IllegalStateException())
                }
            val viewModel = viewModel(failing)
            viewModel.editMedication(
                viewModel.cold,
                viewModel.cold.medications
                    .first()
                    .id,
            )
            val draft = assertNotNull(viewModel.uiState.value.editing).sheet.draft.copy(dose = "2정")
            viewModel.changeDraft(draft)

            // 고친 것이 없으면 저장하지 않고 닫히므로 고친 뒤 저장
            viewModel.confirmMedication()

            assertEquals(MedicationListEvent.SaveFailed, viewModel.events.first())
            assertEquals(
                draft,
                viewModel.uiState.value.editing
                    ?.sheet
                    ?.draft,
            )
            assertFalse(viewModel.uiState.value.isSaving)
            assertEquals(listOf("1정", "1정"), viewModel.cold.medications.map { it.dose })
        }

    @Test
    fun loadFailure_canRetryAndRefreshFailureKeepsList() {
        var isFailing = true
        val flaky =
            object : MedicationBundleRepository by repository {
                override suspend fun getBundles(): ApiResult<List<MedicationBundle>> =
                    if (isFailing) ApiResult.NetworkError(IllegalStateException()) else repository.getBundles()
            }
        val viewModel = viewModel(flaky)
        assertEquals(LoadState.LoadFailed, viewModel.uiState.value.loadState)

        isFailing = false
        viewModel.load()
        assertEquals(3, viewModel.uiState.value.bundles.size)

        isFailing = true
        viewModel.refresh()
        assertEquals(LoadState.Loaded, viewModel.uiState.value.loadState)
        assertEquals(3, viewModel.uiState.value.bundles.size)
    }
}
