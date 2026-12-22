package com.itdam.app.feature.medication

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeMedicationBundleRepository
import com.itdam.app.data.fake.FakeMedicationStore
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationBundleInput
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.repository.MedicationBundleRepository
import com.itdam.app.domain.rule.MedicationBundleSaveBlock
import com.itdam.app.domain.rule.MedicationDraft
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
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class MedicationConfirmViewModelTest {
    // 앱 기준 시간대로 2026-12-22 10:00
    private val today = LocalDate(2026, 12, 22)
    private val timeProvider = FixedTimeProvider(Instant.parse("2026-12-22T01:00:00Z"))
    private val repository = FakeMedicationBundleRepository(FakeMedicationStore(timeProvider))

    private val daily = MedicationDraft(name = "가상약X정", dose = "1정", timeSlots = setOf(MedicationTimeSlot.MORNING), days = 7)
    private val asNeeded = MedicationDraft(name = "예시진통정", dose = "1정", timeSlots = setOf(MedicationTimeSlot.AS_NEEDED))

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(repository: MedicationBundleRepository = this.repository) =
        MedicationConfirmViewModel(
            bundleName = "감기약",
            editingBundleId = null,
            medicationBundleRepository = repository,
            timeProvider = timeProvider,
        )

    private fun MedicationConfirmViewModel.add(draft: MedicationDraft) {
        addMedication()
        changeDraft(draft)
        confirmMedication()
    }

    @Test
    fun open_startsEmptyFromToday() {
        val state = viewModel().uiState.value

        assertEquals(today, state.form.startDate)
        assertTrue(state.form.medications.isEmpty())
        assertEquals(MedicationBundleSaveBlock.NO_MEDICATION, state.saveBlock)
        assertFalse(state.hasInput)
    }

    @Test
    fun addedMedications_stackInOrder() {
        val viewModel = viewModel()

        viewModel.add(daily)
        viewModel.add(asNeeded)

        assertEquals(
            listOf("가상약X정", "예시진통정"),
            viewModel.uiState.value.form.medications
                .map { it.name },
        )
        assertNull(viewModel.uiState.value.editing)
    }

    @Test
    fun incompleteDraftOrClosedSheet_addsNothing() {
        val viewModel = viewModel()

        viewModel.add(daily.copy(days = null))
        assertNotNull(viewModel.uiState.value.editing)
        viewModel.closeSheet()

        assertNull(viewModel.uiState.value.editing)
        assertTrue(
            viewModel.uiState.value.form.medications
                .isEmpty(),
        )
    }

    @Test
    fun editMedication_replacesOnlyThatOne() {
        val viewModel = viewModel()
        viewModel.add(daily)
        viewModel.add(asNeeded)

        viewModel.editMedication(0)
        val editing = assertNotNull(viewModel.uiState.value.editing)
        assertFalse(editing.isNew)
        viewModel.changeDraft(editing.draft.copy(dose = "2정"))
        viewModel.confirmMedication()

        assertEquals(
            listOf("2정", "1정"),
            viewModel.uiState.value.form.medications
                .map { it.dose },
        )
    }

    @Test
    fun deleteMedication_asksThenRemoves() {
        val viewModel = viewModel()
        viewModel.add(daily)
        viewModel.add(asNeeded)
        viewModel.editMedication(0)

        viewModel.requestDeleteMedication()
        viewModel.dismissDeleteDialog()
        assertEquals(2, viewModel.uiState.value.form.medications.size)
        assertNotNull(viewModel.uiState.value.editing)

        viewModel.requestDeleteMedication()
        viewModel.deleteMedication()

        assertEquals(
            "예시진통정",
            viewModel.uiState.value.form.medications
                .single()
                .name,
        )
        assertNull(viewModel.uiState.value.editing)
    }

    @Test
    fun save_storesWholeBundleAtOnce() =
        runTest {
            val viewModel = viewModel()
            viewModel.add(daily)
            assertEquals(MedicationBundleSaveBlock.NOTIFICATION_NOT_ANSWERED, viewModel.uiState.value.saveBlock)
            viewModel.selectNotification(true)
            viewModel.selectStartDate(LocalDate(2026, 12, 20))

            viewModel.save()

            val saved = assertIs<MedicationConfirmEvent.Saved>(viewModel.events.first())
            val bundle = repository.getBundles().getOrNull()?.single { it.id == saved.bundle.id }
            assertEquals("감기약", bundle?.name)
            assertEquals(LocalDate(2026, 12, 20), bundle?.startDate)
            assertEquals(true, bundle?.isNotificationEnabled)
            assertEquals(1, bundle?.medications?.size)
            // 화면을 떠나기 전에 다시 눌러도 두 번 저장되지 않음
            assertFalse(viewModel.uiState.value.canSave)
        }

    @Test
    fun asNeededOnly_savesWithoutNotificationQuestion() {
        val viewModel = viewModel()

        viewModel.add(asNeeded)

        assertFalse(viewModel.uiState.value.asksNotification)
        assertTrue(viewModel.uiState.value.canSave)
    }

    @Test
    fun saveFailure_keepsInputAndAllowsRetry() =
        runTest {
            val failing =
                object : MedicationBundleRepository by repository {
                    override suspend fun createBundle(input: MedicationBundleInput): ApiResult<MedicationBundle> =
                        ApiResult.NetworkError(IllegalStateException())
                }
            val viewModel = viewModel(failing)
            viewModel.add(daily)
            viewModel.selectNotification(false)

            viewModel.save()

            assertEquals(MedicationConfirmEvent.SaveFailed, viewModel.events.first())
            assertEquals(1, viewModel.uiState.value.form.medications.size)
            assertTrue(viewModel.uiState.value.canSave)
        }

    @Test
    fun leave_asksOnlyWithInput() {
        val viewModel = viewModel()
        assertFalse(viewModel.requestLeave())

        viewModel.add(daily)

        assertTrue(viewModel.requestLeave())
        assertTrue(viewModel.uiState.value.isLeaveDialogOpen)
    }
}
