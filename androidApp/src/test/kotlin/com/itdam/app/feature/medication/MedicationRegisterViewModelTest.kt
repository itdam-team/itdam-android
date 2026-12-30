package com.itdam.app.feature.medication

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeMedicationBundleRepository
import com.itdam.app.data.fake.FakeMedicationStore
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationBundleInput
import com.itdam.app.domain.model.MedicationInput
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.repository.MedicationBundleRepository
import com.itdam.app.domain.rule.MedicationLimits
import com.itdam.app.domain.rule.toDraft
import com.itdam.app.feature.testInputDraftSaver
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
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class MedicationRegisterViewModelTest {
    private val timeProvider = FixedTimeProvider(Instant.parse("2026-12-22T01:00:00Z"))
    private val repository = FakeMedicationBundleRepository(FakeMedicationStore(timeProvider))
    private val viewModel by lazy { MedicationRegisterViewModel(testInputDraftSaver()) }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private suspend fun saveBundle(
        name: String,
        vararg medications: MedicationInput,
    ) = assertNotNull(
        repository
            .createBundle(
                MedicationBundleInput(
                    name = name,
                    startDate = LocalDate(2026, 12, 6),
                    isNotificationEnabled = true,
                    medications = medications.toList(),
                ),
            ).getOrNull(),
    )

    private fun medication(
        timeSlots: Set<MedicationTimeSlot> = setOf(MedicationTimeSlot.MORNING),
        days: Int? = 7,
    ) = MedicationInput(name = "가상약X정", dose = "1정", timeSlots = timeSlots, days = days)

    @Test
    fun insertingIntoFullBundleName_keepsWrittenName() {
        val full = "가".repeat(MedicationLimits.BUNDLE_NAME_MAX_LENGTH - 1) + "끝"

        listOf(full, "새$full").forEach(viewModel::changeBundleName)

        assertEquals(full, viewModel.uiState.value.bundleName)
    }

    @Test
    fun bundleAlreadyStacked_isNotStackedAgain() =
        runTest {
            val bundle = saveBundle("감기약", medication())

            viewModel.onBundleSaved(bundle)
            viewModel.onBundleSaved(bundle.copy(name = "바꾼 이름"))

            assertEquals(listOf(bundle.copy(name = "바꾼 이름")), viewModel.uiState.value.savedBundles)
        }

    @Test
    fun bundleName_isRequiredAndLimited() {
        assertFalse(viewModel.uiState.value.canRegister)

        viewModel.changeBundleName("  ")
        assertFalse(viewModel.uiState.value.canRegister)

        viewModel.changeBundleName("가".repeat(MedicationLimits.BUNDLE_NAME_MAX_LENGTH + 5))
        assertTrue(viewModel.uiState.value.canRegister)
        assertEquals(MedicationLimits.BUNDLE_NAME_MAX_LENGTH, viewModel.uiState.value.bundleName.length)
        // 이름을 적은 것만으로는 다음으로 넘어가지 않음
        assertFalse(viewModel.uiState.value.canGoNext)
    }

    @Test
    fun savedBundles_stackAndClearName() =
        runTest {
            viewModel.changeBundleName("감기약")
            viewModel.onBundleSaved(saveBundle("감기약", medication()))
            viewModel.onBundleSaved(saveBundle("혈압약", medication()))

            val state = viewModel.uiState.value
            assertEquals("", state.bundleName)
            assertTrue(state.canGoNext)
            // 예전에 등록한 가상 묶음은 나오지 않음
            assertEquals(listOf("감기약", "혈압약"), state.savedBundles.map { it.name })
        }

    @Test
    fun leave_asksOnlyWhenNameIsWritten() =
        runTest {
            viewModel.onBundleSaved(saveBundle("감기약", medication()))
            assertFalse(viewModel.requestLeave())

            viewModel.changeBundleName("혈압약")

            assertTrue(viewModel.requestLeave())
            assertTrue(viewModel.uiState.value.isLeaveDialogOpen)
        }

    @Test
    fun cardText_dropsTimesAndDaysThatDiffer() =
        runTest {
            val twice = setOf(MedicationTimeSlot.MORNING, MedicationTimeSlot.DINNER)

            assertEquals("복용 시작: 12월 6일 / 1일 2회 7일분", saveBundle("같음", medication(twice), medication(twice)).startText())
            assertEquals("복용 시작: 12월 6일 / 1일 2회", saveBundle("일수 다름", medication(twice), medication(twice, days = null)).startText())
            assertEquals("복용 시작: 12월 6일", saveBundle("모두 다름", medication(twice), medication(days = null)).startText())
        }

    @Test
    fun savedBundle_showsCardEvenWhenListCannotBeLoaded() =
        runTest {
            // 저장은 되지만 목록 조회는 실패하는 저장소
            val listFailing =
                object : MedicationBundleRepository by repository {
                    override suspend fun getBundles(): ApiResult<List<MedicationBundle>> = ApiResult.NetworkError(IllegalStateException())
                }
            val confirmViewModel =
                MedicationConfirmViewModel(
                    bundleName = "감기약",
                    editingBundleId = null,
                    envelope = null,
                    resumesDraft = false,
                    inputDraftSaver = testInputDraftSaver(),
                    medicationBundleRepository = listFailing,
                    timeProvider = timeProvider,
                )
            confirmViewModel.addMedication()
            confirmViewModel.changeDraft(medication().toDraft())
            confirmViewModel.confirmMedication()
            confirmViewModel.selectNotification(true)
            confirmViewModel.save()

            viewModel.onBundleSaved(assertIs<MedicationConfirmEvent.Saved>(confirmViewModel.events.first()).bundle)

            val card =
                viewModel.uiState.value.savedBundles
                    .single()
            assertEquals("감기약", card.name)
            assertEquals("복용 시작: 12월 22일 / 1일 1회 7일분", card.startText())
            assertTrue(viewModel.uiState.value.canGoNext)
        }

    @Test
    fun editedAndDeletedBundles_updateTheirCards() =
        runTest {
            val cold = saveBundle("감기약", medication())
            val pressure = saveBundle("혈압약", medication())
            viewModel.onBundleSaved(cold)
            viewModel.onBundleSaved(pressure)
            viewModel.changeBundleName("적던 이름")

            viewModel.onBundleUpdated(cold.copy(name = "바꾼 이름"))
            assertEquals(
                listOf("바꾼 이름", "혈압약"),
                viewModel.uiState.value.savedBundles
                    .map { it.name },
            )
            assertEquals("적던 이름", viewModel.uiState.value.bundleName)

            viewModel.onBundleDeleted(cold.id)
            viewModel.onBundleDeleted(pressure.id)
            assertFalse(viewModel.uiState.value.canGoNext)
        }
}
