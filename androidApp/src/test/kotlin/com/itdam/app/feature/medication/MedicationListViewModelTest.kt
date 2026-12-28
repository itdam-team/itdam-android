package com.itdam.app.feature.medication

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeMedicationBundleRepository
import com.itdam.app.data.fake.FakeMedicationStore
import com.itdam.app.domain.model.Medication
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationBundleInput
import com.itdam.app.domain.model.MedicationInput
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.repository.MedicationBundleRepository
import com.itdam.app.domain.rule.toInput
import com.itdam.app.feature.questionnaire.LoadState
import kotlinx.coroutines.CompletableDeferred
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

    private val MedicationListViewModel.spare: MedicationBundle
        get() = uiState.value.bundles.first { it.name == "상비약" }

    /** 필요할 때 먹는 약 하나만 든 상비약의 시간대를 바꿔 저장 */
    private fun MedicationListViewModel.changeSpareTimeSlot(timeSlot: MedicationTimeSlot) {
        editMedication(spare, spare.medications.single().id)
        val draft = assertNotNull(uiState.value.editing).sheet.draft
        changeDraft(draft.copy(timeSlots = setOf(timeSlot), isContinuous = true))
        confirmMedication()
    }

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
    fun savingMissingMedication_showsDialogThenClosesSheetAndReloads() =
        runTest {
            val viewModel = viewModel()
            val cold = viewModel.cold
            viewModel.editMedication(cold, cold.medications.first().id)
            viewModel.changeDraft(assertNotNull(viewModel.uiState.value.editing).sheet.draft.copy(dose = "2정"))
            repository.deleteBundle(cold.id)

            viewModel.confirmMedication()
            assertEquals(MissingMedication.MEDICATION, viewModel.uiState.value.missing)
            assertFalse(viewModel.uiState.value.isSaving)
            assertNotNull(viewModel.uiState.value.editing)

            viewModel.confirmMissing()
            val state = viewModel.uiState.value
            assertNull(state.missing)
            assertNull(state.editing)
            assertEquals(listOf("고혈압약", "상비약"), state.bundles.map { it.name })
        }

    @Test
    fun enablingNotificationOfMissingBundle_replacesDialog() =
        runTest {
            val viewModel = viewModel()
            viewModel.changeSpareTimeSlot(MedicationTimeSlot.MORNING)
            repository.deleteBundle(viewModel.spare.id)

            viewModel.enableNotification()
            assertNull(viewModel.uiState.value.notificationAskedBundleId)
            assertEquals(MissingMedication.BUNDLE, viewModel.uiState.value.missing)

            viewModel.confirmMissing()
            assertEquals(
                listOf("감기약", "고혈압약"),
                viewModel.uiState.value.bundles
                    .map { it.name },
            )
        }

    @Test
    fun firstDailyMedication_asksNotificationAndSavesAnswer() =
        runTest {
            val viewModel = viewModel()
            viewModel.changeSpareTimeSlot(MedicationTimeSlot.MORNING)

            // 약은 먼저 저장되고 알림만 이어서 물음
            assertNull(viewModel.uiState.value.editing)
            assertEquals(viewModel.spare.id, viewModel.uiState.value.notificationAskedBundleId)
            assertFalse(assertNotNull(repository.getBundle(viewModel.spare.id).getOrNull()).isNotificationEnabled)

            viewModel.enableNotification()

            assertNull(viewModel.uiState.value.notificationAskedBundleId)
            assertTrue(viewModel.spare.isNotificationEnabled)
            assertEquals(viewModel.spare, repository.getBundle(viewModel.spare.id).getOrNull())
            assertEquals(
                setOf(MedicationTimeSlot.MORNING),
                viewModel.spare.medications
                    .single()
                    .timeSlots,
            )
        }

    @Test
    fun dismissNotificationDialog_keepsMedicationWithoutNotification() =
        runTest {
            val viewModel = viewModel()
            viewModel.changeSpareTimeSlot(MedicationTimeSlot.MORNING)

            viewModel.dismissNotificationDialog()

            assertNull(viewModel.uiState.value.notificationAskedBundleId)
            val saved = assertNotNull(repository.getBundle(viewModel.spare.id).getOrNull())
            assertFalse(saved.isNotificationEnabled)
            assertEquals(setOf(MedicationTimeSlot.MORNING), saved.medications.single().timeSlots)
        }

    @Test
    fun notification_isAskedOnlyWhenFirstDailyMedicationAppears() {
        val viewModel = viewModel()

        // 이미 매일 먹는 약이 있어 등록할 때 알림을 물은 약봉투
        viewModel.editMedication(
            viewModel.cold,
            viewModel.cold.medications
                .first()
                .id,
        )
        viewModel.changeDraft(assertNotNull(viewModel.uiState.value.editing).sheet.draft.copy(dose = "2정"))
        viewModel.confirmMedication()
        assertNull(viewModel.uiState.value.notificationAskedBundleId)

        viewModel.changeSpareTimeSlot(MedicationTimeSlot.MORNING)
        viewModel.enableNotification()
        // 매일 먹는 약이 없어지면 묻지 않고, 다시 생기면 알림이 꺼진 채라 다시 물음
        viewModel.changeSpareTimeSlot(MedicationTimeSlot.AS_NEEDED)
        assertNull(viewModel.uiState.value.notificationAskedBundleId)
        viewModel.changeSpareTimeSlot(MedicationTimeSlot.DINNER)
        assertEquals(viewModel.spare.id, viewModel.uiState.value.notificationAskedBundleId)
    }

    @Test
    fun notificationSaveFailure_keepsDialogForRetry() =
        runTest {
            var isFailing = true
            val flaky =
                object : MedicationBundleRepository by repository {
                    override suspend fun updateBundle(
                        bundleId: String,
                        input: MedicationBundleInput,
                    ): ApiResult<MedicationBundle> =
                        if (isFailing) ApiResult.NetworkError(IllegalStateException()) else repository.updateBundle(bundleId, input)
                }
            val viewModel = viewModel(flaky)
            viewModel.changeSpareTimeSlot(MedicationTimeSlot.MORNING)

            viewModel.enableNotification()
            assertEquals(MedicationListEvent.NotificationSaveFailed, viewModel.events.first())
            assertEquals(viewModel.spare.id, viewModel.uiState.value.notificationAskedBundleId)
            assertFalse(viewModel.uiState.value.isSaving)

            isFailing = false
            viewModel.enableNotification()
            assertNull(viewModel.uiState.value.notificationAskedBundleId)
            assertTrue(viewModel.spare.isNotificationEnabled)
        }

    @Test
    fun enablingNotification_keepsChangesFromOtherDevice() =
        runTest {
            val viewModel = viewModel()
            viewModel.changeSpareTimeSlot(MedicationTimeSlot.MORNING)
            val spare = viewModel.spare
            val added = MedicationInput(name = "가상약Z정", dose = "1정", timeSlots = setOf(MedicationTimeSlot.DINNER))
            val changed = MedicationBundleInput("바꾼 이름", spare.startDate, false, spare.medications.map { it.toInput() } + added)
            repository.updateBundle(spare.id, changed)

            viewModel.enableNotification()

            val saved = assertNotNull(repository.getBundle(spare.id).getOrNull())
            assertTrue(saved.isNotificationEnabled)
            assertEquals("바꾼 이름", saved.name)
            assertEquals(listOf("예시진통정", "가상약Z정"), saved.medications.map { it.name })
            assertTrue(saved in viewModel.uiState.value.bundles)
        }

    @Test
    fun enablingNotification_withoutLatestBundle_savesNothing() =
        runTest {
            var updateCount = 0
            val failing =
                object : MedicationBundleRepository by repository {
                    override suspend fun getBundle(bundleId: String): ApiResult<MedicationBundle> =
                        ApiResult.NetworkError(IllegalStateException())

                    override suspend fun updateBundle(
                        bundleId: String,
                        input: MedicationBundleInput,
                    ): ApiResult<MedicationBundle> {
                        updateCount++
                        return repository.updateBundle(bundleId, input)
                    }
                }
            val viewModel = viewModel(failing)
            viewModel.changeSpareTimeSlot(MedicationTimeSlot.MORNING)

            viewModel.enableNotification()

            assertEquals(MedicationListEvent.NotificationSaveFailed, viewModel.events.first())
            assertEquals(0, updateCount)
            assertEquals(viewModel.spare.id, viewModel.uiState.value.notificationAskedBundleId)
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

    /** 요청한 때의 목록을 응답으로 보내고, [gate]가 있으면 열릴 때까지 응답을 늦추는 저장소 */
    private inner class SlowBundleRepository : MedicationBundleRepository by repository {
        var gate: CompletableDeferred<Unit>? = null

        override suspend fun getBundles(): ApiResult<List<MedicationBundle>> {
            val gate = gate
            val result = repository.getBundles()
            gate?.await()
            return result
        }
    }

    @Test
    fun lateResultOfPreviousRefresh_isIgnored() =
        runTest {
            val slow = SlowBundleRepository()
            val viewModel = viewModel(slow)
            val gate = CompletableDeferred<Unit>()
            slow.gate = gate
            viewModel.refresh()

            // 앞의 조회가 끝나기 전에 약봉투 하나를 지우고 새로 조회
            slow.gate = null
            repository.deleteBundle(viewModel.cold.id)
            viewModel.refresh()
            gate.complete(Unit)

            assertEquals(
                listOf("고혈압약", "상비약"),
                viewModel.uiState.value.bundles
                    .map { it.name },
            )
        }

    @Test
    fun editDuringRefresh_isNotRevertedAndLoadsRest() =
        runTest {
            val slow = SlowBundleRepository()
            val viewModel = viewModel(slow)
            val gate = CompletableDeferred<Unit>()
            repository.deleteBundle(viewModel.spare.id)
            slow.gate = gate
            viewModel.refresh()

            // 앞의 조회가 끝나기 전에 약을 고쳐 저장
            slow.gate = null
            val target = viewModel.cold.medications.first()
            viewModel.editMedication(viewModel.cold, target.id)
            viewModel.changeDraft(assertNotNull(viewModel.uiState.value.editing).sheet.draft.copy(dose = "2정"))
            viewModel.confirmMedication()
            gate.complete(Unit)

            assertEquals(listOf("2정", "1정"), viewModel.cold.medications.map { it.dose })
            // 멈춘 조회가 가져오려던 변경도 다시 조회해 반영
            assertEquals(
                listOf("감기약", "고혈압약"),
                viewModel.uiState.value.bundles
                    .map { it.name },
            )
        }

    @Test
    fun enableNotificationDuringRefresh_isNotReverted() {
        val slow = SlowBundleRepository()
        val viewModel = viewModel(slow)
        viewModel.changeSpareTimeSlot(MedicationTimeSlot.MORNING)
        val gate = CompletableDeferred<Unit>()
        slow.gate = gate
        viewModel.refresh()

        slow.gate = null
        viewModel.enableNotification()
        gate.complete(Unit)

        assertTrue(viewModel.spare.isNotificationEnabled)
    }
}
