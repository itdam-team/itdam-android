package com.itdam.app.feature.visit

import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeVisitRepository
import com.itdam.app.domain.model.VisitDisease
import com.itdam.app.domain.model.VisitSchedule
import com.itdam.app.domain.rule.VisitScheduleLimits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class VisitScheduleInputViewModelTest {
    // 앱 기준 시간대로 2026-11-20 10:00
    private val timeProvider = FixedTimeProvider(Instant.parse("2026-11-20T01:00:00Z"))
    private val repository = FakeVisitRepository(timeProvider)
    private val today = LocalDate(year = 2026, month = 11, day = 20)
    private val tomorrow = LocalDate(year = 2026, month = 11, day = 21)
    private val yesterday = LocalDate(year = 2026, month = 11, day = 19)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun newViewModel(editingVisitId: String? = null) =
        VisitScheduleInputViewModel(editingVisitId = editingVisitId, visitRepository = repository, timeProvider = timeProvider)

    @Test
    fun canSave_afterHospitalTextAndDate() {
        val viewModel = newViewModel()
        assertFalse(viewModel.uiState.value.canSave)

        viewModel.changeHospitalText("예시내과")
        assertFalse(viewModel.uiState.value.canSave)

        viewModel.selectDate(today)
        assertTrue(viewModel.uiState.value.canSave)
    }

    @Test
    fun selectDate_ignoresPastDate() {
        val viewModel = newViewModel()
        viewModel.openCalendar()

        viewModel.selectDate(yesterday)

        assertNull(viewModel.uiState.value.date)
        assertTrue(viewModel.uiState.value.isCalendarOpen)
    }

    @Test
    fun hospitalText_cutAtMaxLength() {
        val viewModel = newViewModel()

        viewModel.changeHospitalText("가".repeat(VisitScheduleLimits.HOSPITAL_TEXT_MAX_LENGTH + 1))

        assertEquals(VisitScheduleLimits.HOSPITAL_TEXT_MAX_LENGTH, viewModel.uiState.value.hospitalText.length)
    }

    @Test
    fun selectTime_collapsesChipsAndSameChipClears() {
        val viewModel = newViewModel()
        val nineAm = LocalTime(hour = 9, minute = 0)
        viewModel.toggleTimeChips()

        viewModel.selectTime(nineAm)
        assertEquals(nineAm, viewModel.uiState.value.time)
        assertFalse(viewModel.uiState.value.isTimeChipsOpen)

        viewModel.toggleTimeChips()
        viewModel.selectTime(nineAm)
        assertNull(viewModel.uiState.value.time)
    }

    @Test
    fun customDiseaseName_shownOnlyForOther() {
        val viewModel = newViewModel()

        viewModel.toggleDisease(VisitDisease.OTHER)
        assertTrue(viewModel.uiState.value.showsCustomDiseaseName)

        viewModel.toggleDisease(VisitDisease.OTHER)
        assertNull(viewModel.uiState.value.disease)
        assertFalse(viewModel.uiState.value.showsCustomDiseaseName)
    }

    @Test
    fun save_newSchedule_createsAndSendsCreated() =
        runTest {
            val viewModel = newViewModel()
            viewModel.changeHospitalText("예시내과")
            viewModel.selectDate(tomorrow)
            viewModel.toggleDisease(VisitDisease.OTHER)
            viewModel.changeCustomDiseaseName("위염")
            viewModel.applyPrepNote("혈압 수첩 챙기기")

            viewModel.save()

            val event = assertIs<VisitScheduleInputEvent.Created>(viewModel.events.first())
            val saved = repository.getVisitSchedule(event.visitId).getOrNull()
            assertEquals(
                VisitSchedule(
                    hospitalText = "예시내과",
                    date = tomorrow,
                    disease = VisitDisease.OTHER,
                    customDiseaseName = "위염",
                    prepNote = "혈압 수첩 챙기기",
                ),
                saved,
            )
        }

    @Test
    fun requestLeave_opensDialogOnlyWithInput() {
        val viewModel = newViewModel()
        assertFalse(viewModel.requestLeave())

        viewModel.changeHospitalText("예시내과")

        assertTrue(viewModel.requestLeave())
        assertTrue(viewModel.uiState.value.isLeaveDialogOpen)
    }

    @Test
    fun editing_fillsSavedValuesWithoutUnsavedChanges() =
        runTest {
            val visitId = createSchedule()

            val viewModel = newViewModel(editingVisitId = visitId)

            val state = viewModel.uiState.value
            assertTrue(state.isEditing)
            assertEquals("예시내과", state.hospitalText)
            assertEquals(tomorrow, state.date)
            assertFalse(state.hasUnsavedChanges)
            assertFalse(viewModel.requestLeave())
        }

    @Test
    fun editing_saveUpdatesAndSendsUpdated() =
        runTest {
            val visitId = createSchedule()
            val viewModel = newViewModel(editingVisitId = visitId)

            viewModel.changeHospitalText("예시안과")
            assertTrue(viewModel.uiState.value.hasUnsavedChanges)
            viewModel.save()

            assertEquals(VisitScheduleInputEvent.Updated, viewModel.events.first())
            assertEquals("예시안과", repository.getVisitSchedule(visitId).getOrNull()?.hospitalText)
        }

    @Test
    fun editing_deleteRemovesAndSendsDeleted() =
        runTest {
            val visitId = createSchedule()
            val viewModel = newViewModel(editingVisitId = visitId)

            viewModel.requestDelete()
            assertTrue(viewModel.uiState.value.isDeleteDialogOpen)
            viewModel.delete()

            assertEquals(VisitScheduleInputEvent.Deleted, viewModel.events.first())
            assertNull(repository.getVisitSchedule(visitId).getOrNull())
        }

    @Test
    fun editing_unknownVisitShowsLoadFailed() {
        val viewModel = newViewModel(editingVisitId = "없는 id")

        assertTrue(viewModel.uiState.value.isLoadFailed)
        assertFalse(viewModel.uiState.value.canSave)
    }

    private suspend fun createSchedule(): String =
        repository.createVisitSchedule(VisitSchedule(hospitalText = "예시내과", date = tomorrow)).getOrNull()!!
}
