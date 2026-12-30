package com.itdam.app.feature.medication

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeEnvelopeReadRepository
import com.itdam.app.data.fake.FakeMedicationBundleRepository
import com.itdam.app.data.fake.FakeMedicationStore
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationBundleInput
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.repository.MedicationBundleRepository
import com.itdam.app.domain.rule.MedicationBundleSaveBlock
import com.itdam.app.domain.rule.MedicationDraft
import com.itdam.app.domain.rule.MedicationLimits
import com.itdam.app.feature.questionnaire.LoadState
import com.itdam.app.feature.testInputDraftSaver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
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
import kotlin.test.assertNotEquals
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
            envelope = null,
            resumesDraft = false,
            inputDraftSaver = testInputDraftSaver(),
            medicationBundleRepository = repository,
            timeProvider = timeProvider,
        )

    private fun MedicationConfirmViewModel.add(draft: MedicationDraft) {
        addMedication()
        changeDraft(draft)
        confirmMedication()
    }

    @Test
    fun insertingIntoFullBundleName_keepsWrittenName() =
        runTest {
            val viewModel = editingViewModel(savedBundle(daily).id)
            val full = "가".repeat(MedicationLimits.BUNDLE_NAME_MAX_LENGTH - 1) + "끝"

            listOf(full, "새$full").forEach(viewModel::changeBundleName)

            assertEquals(full, viewModel.uiState.value.form.name)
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
    fun saveAfterLostResponse_doesNotRegisterTwice() =
        runTest {
            var isConnected = false
            val unstable =
                object : MedicationBundleRepository by repository {
                    override suspend fun createBundle(input: MedicationBundleInput): ApiResult<MedicationBundle> {
                        val result = repository.createBundle(input)
                        return if (isConnected) result else ApiResult.NetworkError(IllegalStateException())
                    }

                    override suspend fun getBundles(): ApiResult<List<MedicationBundle>> =
                        if (isConnected) repository.getBundles() else ApiResult.NetworkError(IllegalStateException())
                }
            val countBefore = assertNotNull(repository.getBundles().getOrNull()).size
            val viewModel = viewModel(unstable)
            viewModel.add(daily)
            viewModel.selectNotification(true)
            viewModel.save()
            assertEquals(MedicationConfirmEvent.SaveFailed, viewModel.events.first())

            isConnected = true
            viewModel.selectNotification(false)
            viewModel.save()

            val saved = assertIs<MedicationConfirmEvent.Saved>(viewModel.events.first()).bundle
            assertFalse(saved.isNotificationEnabled)
            assertEquals(countBefore + 1, repository.getBundles().getOrNull()?.size)
        }

    @Test
    fun leave_asksOnlyWithInput() {
        val viewModel = viewModel()
        assertFalse(viewModel.requestLeave())

        viewModel.add(daily)

        assertTrue(viewModel.requestLeave())
        assertTrue(viewModel.uiState.value.isLeaveDialogOpen)
    }

    private suspend fun savedBundle(vararg drafts: MedicationDraft): MedicationBundle =
        assertNotNull(
            repository
                .createBundle(
                    MedicationBundleInput(
                        name = "감기약",
                        startDate = LocalDate(2026, 12, 20),
                        isNotificationEnabled = true,
                        medications = drafts.map { it.toInput() },
                    ),
                ).getOrNull(),
        )

    private fun editingViewModel(
        bundleId: String,
        repository: MedicationBundleRepository = this.repository,
    ) = MedicationConfirmViewModel(
        bundleName = null,
        editingBundleId = bundleId,
        envelope = null,
        resumesDraft = false,
        inputDraftSaver = testInputDraftSaver(),
        medicationBundleRepository = repository,
        timeProvider = timeProvider,
    )

    @Test
    fun editing_opensFilledWithoutUnsavedInput() =
        runTest {
            val state = editingViewModel(savedBundle(daily).id).uiState.value

            assertTrue(state.isEditing)
            assertEquals("감기약", state.form.name)
            assertEquals(LocalDate(2026, 12, 20), state.form.startDate)
            assertEquals(true, state.form.isNotificationEnabled)
            assertFalse(state.hasInput)
            assertTrue(state.canSave)
        }

    @Test
    fun editing_savesNameAndMedicationsKeepingIds() =
        runTest {
            val bundle = savedBundle(daily)
            val viewModel = editingViewModel(bundle.id)

            viewModel.changeBundleName("")
            assertEquals(MedicationBundleSaveBlock.NO_NAME, viewModel.uiState.value.saveBlock)
            viewModel.changeBundleName("바꾼 이름")
            viewModel.add(asNeeded)
            assertTrue(viewModel.uiState.value.hasInput)
            // 누르기 전에는 저장된 묶음 그대로
            assertEquals("감기약", repository.getBundle(bundle.id).getOrNull()?.name)
            viewModel.save()

            val saved = assertIs<MedicationConfirmEvent.Saved>(viewModel.events.first()).bundle
            assertEquals(bundle.id, saved.id)
            assertEquals("바꾼 이름", repository.getBundle(bundle.id).getOrNull()?.name)
            assertEquals(bundle.medications.single().id, saved.medications.first().id)
            assertEquals(2, saved.medications.size)
        }

    @Test
    fun editing_asNeededOnlyBundleAsksNotificationAfterAddingDaily() =
        runTest {
            val viewModel = editingViewModel(savedBundle(asNeeded).id)
            assertTrue(viewModel.uiState.value.canSave)

            viewModel.add(daily)

            assertEquals(MedicationBundleSaveBlock.NOTIFICATION_NOT_ANSWERED, viewModel.uiState.value.saveBlock)
        }

    @Test
    fun deleteBundle_asksThenDeletes() =
        runTest {
            val bundle = savedBundle(daily)
            val viewModel = editingViewModel(bundle.id)

            viewModel.requestDeleteBundle()
            viewModel.dismissDeleteBundleDialog()
            assertNotNull(repository.getBundle(bundle.id).getOrNull())

            viewModel.requestDeleteBundle()
            viewModel.deleteBundle()

            assertEquals(MedicationConfirmEvent.Deleted(bundle.id), viewModel.events.first())
            assertNull(repository.getBundle(bundle.id).getOrNull())
        }

    @Test
    fun deleteFailure_keepsScreenAndAllowsRetry() =
        runTest {
            val failing =
                object : MedicationBundleRepository by repository {
                    override suspend fun deleteBundle(bundleId: String): ApiResult<Unit> = ApiResult.NetworkError(IllegalStateException())
                }
            val viewModel = editingViewModel(savedBundle(daily).id, failing)

            viewModel.deleteBundle()

            assertEquals(MedicationConfirmEvent.SaveFailed, viewModel.events.first())
            assertTrue(viewModel.uiState.value.canSave)
        }

    @Test
    fun editingLoadFailure_canRetry() =
        runTest {
            val bundle = savedBundle(daily)
            var isFailing = true
            val flaky =
                object : MedicationBundleRepository by repository {
                    override suspend fun getBundle(bundleId: String): ApiResult<MedicationBundle> =
                        if (isFailing) ApiResult.NetworkError(IllegalStateException()) else repository.getBundle(bundleId)
                }
            val viewModel = editingViewModel(bundle.id, flaky)
            assertEquals(LoadState.LoadFailed, viewModel.uiState.value.loadState)
            assertFalse(viewModel.uiState.value.canSave)

            isFailing = false
            viewModel.load()

            assertEquals(LoadState.Loaded, viewModel.uiState.value.loadState)
            assertEquals("감기약", viewModel.uiState.value.form.name)
        }

    @Test
    fun openingMissingBundle_showsDialogInsteadOfRetryAndLeaves() =
        runTest {
            val bundle = savedBundle(daily)
            repository.deleteBundle(bundle.id)

            val viewModel = editingViewModel(bundle.id)
            assertTrue(viewModel.uiState.value.isMissingDialogOpen)
            assertNotEquals(LoadState.LoadFailed, viewModel.uiState.value.loadState)

            viewModel.confirmMissing()
            assertFalse(viewModel.uiState.value.isMissingDialogOpen)
            assertEquals(MedicationConfirmEvent.Deleted(bundle.id), viewModel.events.first())
        }

    @Test
    fun savingMissingBundle_showsDialogWithoutFailureToast() =
        runTest {
            val bundle = savedBundle(daily)
            val viewModel = editingViewModel(bundle.id)
            viewModel.changeBundleName("바꾼 이름")
            repository.deleteBundle(bundle.id)

            viewModel.save()
            assertTrue(viewModel.uiState.value.isMissingDialogOpen)
            assertFalse(viewModel.uiState.value.isSaving)
            // 적던 이름은 확인할 때까지 그대로 보임
            assertEquals("바꾼 이름", viewModel.uiState.value.form.name)

            // 저장 실패를 먼저 알리지 않고 확인한 뒤 바로 나감
            viewModel.confirmMissing()
            assertEquals(MedicationConfirmEvent.Deleted(bundle.id), viewModel.events.first())
        }

    @Test
    fun sheet_knowsWhetherDraftChanged() {
        val viewModel = viewModel()
        viewModel.addMedication()
        assertEquals(
            false,
            viewModel.uiState.value.editing
                ?.hasChanges,
        )

        viewModel.changeDraft(daily)

        assertEquals(
            true,
            viewModel.uiState.value.editing
                ?.hasChanges,
        )
    }

    // 찍은 날은 오늘, 조제일자는 그 하루 전이고 약 셋 가운데 둘째만 시간대 · 투약일수를 못 읽음
    private suspend fun capturedEnvelope(): CapturedEnvelope =
        CapturedEnvelope(
            reading = assertNotNull(FakeEnvelopeReadRepository().readEnvelope(ByteArray(0), today).getOrNull()),
            capturedOn = today,
        )

    private fun photoViewModel(envelope: CapturedEnvelope) =
        MedicationConfirmViewModel(
            bundleName = "감기약",
            editingBundleId = null,
            envelope = envelope,
            resumesDraft = false,
            inputDraftSaver = testInputDraftSaver(),
            medicationBundleRepository = repository,
            timeProvider = timeProvider,
        )

    @Test
    fun photo_startsWithReadMedicationsAndDispensingDate() =
        runTest {
            val state = photoViewModel(capturedEnvelope()).uiState.value

            assertTrue(state.isFromPhoto)
            assertEquals(3, state.form.medications.size)
            assertEquals(LocalDate(2026, 12, 21), state.form.startDate)
            assertTrue(state.hasInput)
            assertFalse(state.hasMedicationChanges)
        }

    @Test
    fun photoWithoutDispensingDate_startsFromCapturedDay() =
        runTest {
            val envelope = capturedEnvelope()

            val state = photoViewModel(envelope.copy(reading = envelope.reading.copy(dispensingDate = null))).uiState.value

            assertEquals(today, state.form.startDate)
        }

    @Test
    fun uncheckedMedication_blocksSaveUntilConfirmed() =
        runTest {
            val viewModel = photoViewModel(capturedEnvelope())
            viewModel.selectNotification(true)
            assertEquals(MedicationBundleSaveBlock.NEEDS_CHECK, viewModel.uiState.value.saveBlock)

            viewModel.editMedication(1)
            // 칸을 채우지 않으면 [약 수정하기]를 눌러도 그대로
            viewModel.confirmMedication()
            val editing = assertNotNull(viewModel.uiState.value.editing)
            viewModel.changeDraft(editing.draft.toggleTimeSlot(MedicationTimeSlot.DINNER).copy(days = 5))
            viewModel.confirmMedication()

            assertTrue(viewModel.uiState.value.canSave)
            viewModel.save()
            val saved = assertIs<MedicationConfirmEvent.Saved>(viewModel.events.first()).bundle
            assertEquals(listOf(7, 5, null), saved.medications.map { it.days })
        }

    @Test
    fun deletingUncheckedMedication_alsoAllowsSave() =
        runTest {
            val viewModel = photoViewModel(capturedEnvelope())
            viewModel.selectNotification(false)

            viewModel.editMedication(1)
            viewModel.deleteMedication()

            assertTrue(viewModel.uiState.value.canSave)
        }

    @Test
    fun retake_asksOnlyAfterChangesAndKeepsPickedDate() =
        runTest {
            val envelope = capturedEnvelope()
            val viewModel = photoViewModel(envelope)
            assertFalse(viewModel.requestRetake())

            viewModel.add(daily)
            viewModel.selectStartDate(LocalDate(2026, 12, 1))
            viewModel.selectNotification(true)
            assertTrue(viewModel.requestRetake())
            assertTrue(viewModel.uiState.value.isRetakeDialogOpen)
            viewModel.dismissRetakeDialog()
            // 새로 읽기 전에는 목록이 그대로
            assertEquals(4, viewModel.uiState.value.form.medications.size)

            viewModel.applyEnvelope(envelope)

            val form = viewModel.uiState.value.form
            assertEquals(3, form.medications.size)
            assertEquals(LocalDate(2026, 12, 1), form.startDate)
            assertEquals(true, form.isNotificationEnabled)
        }

    @Test
    fun inputWhileSaving_isIgnored() =
        runTest {
            val viewModel = viewModel(neverRespondingRepository())
            viewModel.add(daily)
            viewModel.selectNotification(true)
            viewModel.save()
            val saving = viewModel.uiState.value
            assertTrue(saving.isSaving)

            viewModel.changeBundleName("저장 중에 고친 이름")
            viewModel.selectStartDate(LocalDate(2026, 12, 1))
            viewModel.selectNotification(false)
            viewModel.add(asNeeded)
            viewModel.editMedication(0)
            viewModel.deleteMedication()
            viewModel.openCalendar()
            viewModel.requestDeleteBundle()
            // 참이면 촬영 화면으로 가지 않고 머묾
            assertTrue(viewModel.requestRetake())

            assertEquals(saving, viewModel.uiState.value)
        }

    @Test
    fun saveWithLeaveDialogOpen_isIgnoredUntilDismissed() =
        runTest {
            val viewModel = viewModel(neverRespondingRepository())
            viewModel.add(daily)
            viewModel.selectNotification(true)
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
    fun saveWithDeleteOrRetakeDialogOpen_isIgnoredUntilDismissed() =
        runTest {
            // 확인 팝업마다 여는 동작과 닫는 동작
            val dialogs =
                listOf<Pair<(MedicationConfirmViewModel) -> Unit, (MedicationConfirmViewModel) -> Unit>>(
                    Pair({ it.requestDeleteMedication() }, { it.dismissDeleteDialog() }),
                    Pair({ it.requestDeleteBundle() }, { it.dismissDeleteBundleDialog() }),
                    Pair({ it.requestRetake() }, { it.dismissRetakeDialog() }),
                )

            dialogs.forEach { (open, dismiss) ->
                val viewModel = viewModel(neverRespondingRepository())
                // 사진에서 읽은 약을 모두 빼고 다시 적어, 다시 촬영할 때 확인 팝업이 뜨게 함
                viewModel.applyEnvelope(capturedEnvelope())
                repeat(viewModel.uiState.value.form.medications.size) {
                    viewModel.editMedication(0)
                    viewModel.deleteMedication()
                }
                viewModel.add(daily)
                viewModel.selectNotification(true)
                open(viewModel)
                val asking = viewModel.uiState.value
                assertTrue(asking.isAnyDialogOpen)

                viewModel.save()
                assertEquals(asking, viewModel.uiState.value)

                dismiss(viewModel)
                viewModel.save()

                assertTrue(viewModel.uiState.value.isSaving)
            }
        }

    // 저장을 처리하는 동안에 머무는 저장소
    private fun neverRespondingRepository() =
        object : MedicationBundleRepository by repository {
            override suspend fun createBundle(input: MedicationBundleInput): ApiResult<MedicationBundle> = awaitCancellation()
        }
}
