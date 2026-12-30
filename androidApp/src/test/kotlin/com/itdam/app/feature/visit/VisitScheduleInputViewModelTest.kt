package com.itdam.app.feature.visit

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeVisitRepository
import com.itdam.app.domain.model.VisitDisease
import com.itdam.app.domain.model.VisitSchedule
import com.itdam.app.domain.repository.VisitRepository
import com.itdam.app.domain.rule.VisitScheduleLimits
import com.itdam.app.feature.testInputDraftSaver
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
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

    private fun newViewModel(
        editingVisitId: String? = null,
        visitRepository: VisitRepository = repository,
    ) = VisitScheduleInputViewModel(
        editingVisitId = editingVisitId,
        visitRepository = visitRepository,
        timeProvider = timeProvider,
        inputDraftSaver = testInputDraftSaver(),
    )

    @Test
    fun insertingIntoFullText_keepsWrittenText() {
        val viewModel = newViewModel()
        val hospital = "가".repeat(VisitScheduleLimits.HOSPITAL_TEXT_MAX_LENGTH - 1) + "끝"
        val disease = "가".repeat(VisitScheduleLimits.CUSTOM_DISEASE_NAME_MAX_LENGTH - 1) + "끝"

        listOf(hospital, "새$hospital").forEach(viewModel::changeHospitalText)
        listOf(disease, "새$disease").forEach(viewModel::changeCustomDiseaseName)

        assertEquals(hospital, viewModel.uiState.value.hospitalText)
        assertEquals(disease, viewModel.uiState.value.customDiseaseName)
    }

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
    fun save_twice_createsOneSchedule() =
        runTest(UnconfinedTestDispatcher()) {
            val countBefore = upcomingCount()
            val viewModel = newViewModel()
            val events = mutableListOf<VisitScheduleInputEvent>()
            backgroundScope.launch { viewModel.events.toList(events) }
            viewModel.changeHospitalText("예시내과")
            viewModel.selectDate(tomorrow)

            viewModel.save()
            // 저장에 성공해 화면이 넘어가는 동안 또 누름
            viewModel.save()

            assertEquals(countBefore + 1, upcomingCount())
            assertIs<VisitScheduleInputEvent.Created>(events.single())
        }

    @Test
    fun save_failureCanBeTriedAgain() =
        runTest {
            var isFailing = true
            val flaky =
                object : VisitRepository by repository {
                    override suspend fun createVisitSchedule(schedule: VisitSchedule): ApiResult<String> =
                        if (isFailing) ApiResult.NetworkError(IllegalStateException()) else repository.createVisitSchedule(schedule)
                }
            val viewModel = newViewModel(visitRepository = flaky)
            viewModel.changeHospitalText("예시내과")
            viewModel.selectDate(tomorrow)

            viewModel.save()
            assertEquals(VisitScheduleInputEvent.SaveFailed, viewModel.events.first())

            isFailing = false
            viewModel.save()
            assertIs<VisitScheduleInputEvent.Created>(viewModel.events.first())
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
    fun editing_deleteTwice_sendsDeletedOnce() =
        runTest(UnconfinedTestDispatcher()) {
            val viewModel = newViewModel(editingVisitId = createSchedule())
            val events = mutableListOf<VisitScheduleInputEvent>()
            backgroundScope.launch { viewModel.events.toList(events) }

            viewModel.requestDelete()
            viewModel.delete()
            viewModel.delete()

            assertEquals(listOf<VisitScheduleInputEvent>(VisitScheduleInputEvent.Deleted), events)
        }

    @Test
    fun editing_unknownVisitShowsLoadFailed() {
        val viewModel = newViewModel(editingVisitId = "없는 id")

        assertTrue(viewModel.uiState.value.isLoadFailed)
        assertFalse(viewModel.uiState.value.canSave)
    }

    @Test
    fun leavingWhileSavingOrDeleting_isIgnoredUntilItFails() =
        runTest {
            val response = CompletableDeferred<Unit>()
            // 저장과 삭제의 응답이 늦고 실패하는 저장소
            val slowRepository =
                object : VisitRepository by repository {
                    override suspend fun updateVisitSchedule(
                        visitId: String,
                        schedule: VisitSchedule,
                    ): ApiResult<Unit> = deleteVisitSchedule(visitId)

                    override suspend fun deleteVisitSchedule(visitId: String): ApiResult<Unit> {
                        response.await()
                        return ApiResult.NetworkError(IllegalStateException())
                    }
                }
            val id = createSchedule()
            val saving = newViewModel(editingVisitId = id, visitRepository = slowRepository)
            saving.changeHospitalText("예시안과")
            saving.save()
            val deleting = newViewModel(editingVisitId = id, visitRepository = slowRepository)
            deleting.delete()

            listOf(saving, deleting).forEach { viewModel ->
                assertTrue(viewModel.uiState.value.isSaving)
                // 참이면 화면에 머묾
                assertTrue(viewModel.requestLeave())
                assertFalse(viewModel.uiState.value.isLeaveDialogOpen)
            }

            response.complete(Unit)

            assertTrue(saving.requestLeave())
            assertTrue(saving.uiState.value.isLeaveDialogOpen)
            // 고친 것이 없으면 묻지 않고 나감
            assertFalse(deleting.requestLeave())
        }

    @Test
    fun inputWhileSaving_isIgnored() =
        runTest {
            val viewModel = newViewModel(visitRepository = neverRespondingRepository())
            viewModel.changeHospitalText("예시안과")
            viewModel.selectDate(tomorrow)
            viewModel.save()
            val saving = viewModel.uiState.value
            assertTrue(saving.isSaving)

            viewModel.changeHospitalText("저장 중에 고친 병원")
            viewModel.selectDate(today)
            viewModel.selectTime(LocalTime(hour = 14, minute = 0))
            viewModel.toggleTimeChips()
            viewModel.toggleDisease(VisitDisease.OTHER)
            viewModel.changeCustomDiseaseName("가상 병명")
            viewModel.applyPrepNote("저장 중에 적은 준비물")
            viewModel.openCalendar()
            viewModel.openPrepNoteSheet()
            viewModel.requestDelete()

            assertEquals(saving, viewModel.uiState.value)
        }

    @Test
    fun saveWithLeaveDialogOpen_isIgnoredUntilDismissed() =
        runTest {
            val viewModel = newViewModel(visitRepository = neverRespondingRepository())
            viewModel.changeHospitalText("예시안과")
            viewModel.selectDate(tomorrow)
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
    fun saveWithDeleteDialogOpen_isIgnoredUntilDismissed() =
        runTest {
            val viewModel = newViewModel(visitRepository = neverRespondingRepository())
            viewModel.changeHospitalText("예시안과")
            viewModel.selectDate(tomorrow)
            viewModel.requestDelete()
            val asking = viewModel.uiState.value
            assertTrue(asking.isDeleteDialogOpen)

            viewModel.save()
            assertEquals(asking, viewModel.uiState.value)

            viewModel.dismissDeleteDialog()
            viewModel.save()

            assertTrue(viewModel.uiState.value.isSaving)
        }

    // 저장을 처리하는 동안에 머무는 저장소
    private fun neverRespondingRepository() =
        object : VisitRepository by repository {
            override suspend fun createVisitSchedule(schedule: VisitSchedule): ApiResult<String> = awaitCancellation()
        }

    private suspend fun upcomingCount(): Int =
        repository
            .getUpcomingVisitCards()
            .getOrNull()
            .orEmpty()
            .size

    private suspend fun createSchedule(): String =
        repository.createVisitSchedule(VisitSchedule(hospitalText = "예시내과", date = tomorrow)).getOrNull()!!
}
