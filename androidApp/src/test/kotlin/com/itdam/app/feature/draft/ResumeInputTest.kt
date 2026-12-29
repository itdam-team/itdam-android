package com.itdam.app.feature.draft

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeMedicationBundleRepository
import com.itdam.app.data.fake.FakeMedicationStore
import com.itdam.app.data.fake.FakeQuestionnaireRepository
import com.itdam.app.data.fake.FakeVisitRepository
import com.itdam.app.domain.model.BloodPressure
import com.itdam.app.domain.model.InputDraftKey
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationBundleInput
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.NextVisitAnswer
import com.itdam.app.domain.model.VisitDisease
import com.itdam.app.domain.model.VisitMemo
import com.itdam.app.domain.model.VisitSchedule
import com.itdam.app.domain.repository.MedicationBundleRepository
import com.itdam.app.domain.rule.MedicationDraft
import com.itdam.app.feature.MemoryInputDraftRepository
import com.itdam.app.feature.medication.MedicationConfirmEvent
import com.itdam.app.feature.medication.MedicationConfirmViewModel
import com.itdam.app.feature.medication.MedicationRegisterViewModel
import com.itdam.app.feature.questionnaire.CurrentMedicationViewModel
import com.itdam.app.feature.testInputDraftSaver
import com.itdam.app.feature.visit.CheatSheetLeaveTarget
import com.itdam.app.feature.visit.CheatSheetViewModel
import com.itdam.app.feature.visit.MemoItemTarget
import com.itdam.app.feature.visit.MemoSection
import com.itdam.app.feature.visit.VisitScheduleInputViewModel
import com.itdam.app.feature.visit.VisitSummaryViewModel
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
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/** 화면마다 적던 내용을 남기고 다시 열었을 때 이어지는지, ViewModel을 새로 만드는 것으로 앱을 다시 켠 것을 대신함 */
@OptIn(ExperimentalCoroutinesApi::class)
class ResumeInputTest {
    // 앱 기준 시간대로 2026-11-20 10:00
    private val timeProvider = FixedTimeProvider(Instant.parse("2026-11-20T01:00:00Z"))
    private val today = LocalDate(2026, 11, 20)
    private val visits = FakeVisitRepository(timeProvider)
    private val medicationStore = FakeMedicationStore(timeProvider)
    private val bundles = FakeMedicationBundleRepository(medicationStore)
    private val storage = MemoryInputDraftRepository()
    private val daily = MedicationDraft(name = "가상약X정", dose = "1정", timeSlots = setOf(MedicationTimeSlot.MORNING), days = 7)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private suspend fun createVisit(disease: VisitDisease? = VisitDisease.HYPERTENSION): String =
        visits.createVisitSchedule(VisitSchedule(hospitalText = "예시내과", date = today, disease = disease)).getOrNull()!!

    private fun memoViewModel(visitId: String) =
        CheatSheetViewModel(visitId, isWritingAhead = true, visitRepository = visits, inputDraftSaver = testInputDraftSaver(storage))

    private fun summaryViewModel(visitId: String) =
        VisitSummaryViewModel(
            visitId,
            visitRepository = visits,
            timeProvider = timeProvider,
            inputDraftSaver = testInputDraftSaver(storage),
        )

    private fun medicationViewModel(
        bundleName: String? = null,
        resumesDraft: Boolean = false,
        editingBundleId: String? = null,
        repository: MedicationBundleRepository = bundles,
    ) = MedicationConfirmViewModel(
        bundleName = bundleName,
        editingBundleId = editingBundleId,
        envelope = null,
        resumesDraft = resumesDraft,
        medicationBundleRepository = repository,
        inputDraftSaver = testInputDraftSaver(storage),
        timeProvider = timeProvider,
    )

    private fun MedicationConfirmViewModel.add(draft: MedicationDraft) {
        addMedication()
        changeDraft(draft)
        confirmMedication()
    }

    private val question = MemoItemTarget(MemoSection.QUESTION, 0)

    @Test
    fun memo_resumesEvenHalfWrittenVitals() =
        runTest {
            val id = createVisit()
            memoViewModel(id).apply {
                assertFalse(uiState.value.isDraftRestored)
                changeItem(question, "가상 질문")
                changeVitals { it.withSystolic("128") }
            }

            val resumed = memoViewModel(id).uiState.value

            assertTrue(resumed.isDraftRestored)
            assertEquals(listOf("가상 질문"), resumed.questions)
            assertEquals("128", resumed.vitals.systolicText)
            assertTrue(resumed.hasUnsavedChanges)
        }

    @Test
    fun memo_isDeletedWhenSavedRevertedOrDiscarded() =
        runTest {
            val id = createVisit(disease = null)

            memoViewModel(id).apply {
                changeItem(question, "가상 질문")
                changeItem(question, "")
            }
            assertTrue(storage.drafts.isEmpty())

            memoViewModel(id).apply {
                changeItem(question, "버릴 질문")
                assertTrue(requestLeave(CheatSheetLeaveTarget.BACK))
                assertFalse(storage.drafts.isEmpty())
                confirmLeave()
            }
            assertTrue(storage.drafts.isEmpty())

            memoViewModel(id).apply {
                changeItem(question, "저장할 질문")
                save()
            }
            assertTrue(storage.drafts.isEmpty())
            assertEquals(listOf("저장할 질문"), memoViewModel(id).uiState.value.questions)
        }

    @Test
    fun changedDisease_ignoresHiddenVitals() =
        runTest {
            val id = createVisit()
            memoViewModel(id).changeVitals { it.withSystolic("128") }
            visits.updateVisitSchedule(id, VisitSchedule(hospitalText = "예시내과", date = today, disease = VisitDisease.DIABETES))

            val reopened = memoViewModel(id).uiState.value

            assertFalse(reopened.isDraftRestored)
            assertFalse(reopened.hasUnsavedChanges)
            assertTrue(storage.drafts.isEmpty())
        }

    @Test
    fun summary_resumesAfterLeavingAndDropsPassedDate() =
        runTest {
            val id = createVisit()
            summaryViewModel(id).apply {
                changeHeardExplanation("가상 설명")
                toggleNextVisit(NextVisitAnswer.SCHEDULED)
                selectNextVisitDate(LocalDate(2026, 11, 21))
                assertFalse(requestLeave())
            }

            val sameDay = summaryViewModel(id).uiState.value
            assertTrue(sameDay.isDraftRestored)
            assertEquals("가상 설명", sameDay.heardExplanation)
            assertEquals(LocalDate(2026, 11, 21), sameDay.nextVisitDate)

            timeProvider.instant += 5.days
            val later = summaryViewModel(id).uiState.value
            assertEquals(NextVisitAnswer.SCHEDULED, later.nextVisit)
            assertNull(later.nextVisitDate)
        }

    @Test
    fun summary_keepsVitalsSavedAfterLeaving() =
        runTest {
            val id = createVisit()
            visits.saveVisitMemo(id, VisitMemo(bloodPressure = BloodPressure(systolic = 120, diastolic = 80)))
            summaryViewModel(id).changeHeardExplanation("가상 설명")
            visits.saveVisitMemo(id, VisitMemo(bloodPressure = BloodPressure(systolic = 145, diastolic = 95)))

            val resumed = summaryViewModel(id).uiState.value

            assertEquals("가상 설명", resumed.heardExplanation)
            assertEquals("145", resumed.vitals.systolicText)
        }

    @Test
    fun deletedVisit_leavesNoInput() =
        runTest {
            val id = createVisit()
            memoViewModel(id).changeItem(question, "가상 질문")
            summaryViewModel(id).changeHeardExplanation("가상 설명")
            assertEquals(2, storage.drafts.size)

            VisitScheduleInputViewModel(id, visits, timeProvider, testInputDraftSaver(storage)).delete()

            assertTrue(storage.drafts.isEmpty())
        }

    @Test
    fun medication_resumesListAndIsDeletedWhenSaved() =
        runTest {
            medicationViewModel(bundleName = "가상 묶음").apply {
                add(daily)
                selectNotification(true)
            }

            val resumed = medicationViewModel(resumesDraft = true)
            assertTrue(resumed.uiState.value.isDraftRestored)
            assertEquals("가상 묶음", resumed.uiState.value.form.name)
            assertEquals(listOf(daily), resumed.uiState.value.form.medications)
            assertEquals(true, resumed.uiState.value.form.isNotificationEnabled)

            resumed.save()
            assertTrue(storage.drafts.isEmpty())
        }

    @Test
    fun medication_savedBeforeAppStopped_isNotRegisteredTwice() =
        runTest {
            val before = bundles.getBundles().getOrNull()!!.size
            // 서버에는 저장됐지만 응답을 받기 전에 앱이 꺼진 것
            val responseLost =
                object : MedicationBundleRepository by bundles {
                    override suspend fun createBundle(input: MedicationBundleInput): ApiResult<MedicationBundle> {
                        bundles.createBundle(input)
                        awaitCancellation()
                    }
                }
            medicationViewModel(bundleName = "가상 묶음", repository = responseLost).apply {
                add(daily)
                selectNotification(true)
                save()
            }

            medicationViewModel(resumesDraft = true).save()

            assertEquals(before + 1, bundles.getBundles().getOrNull()!!.size)
            assertTrue(storage.drafts.isEmpty())
        }

    @Test
    fun medication_startsTodayUnlessDateWasPicked() =
        runTest {
            medicationViewModel(bundleName = "가상 묶음").add(daily)
            timeProvider.instant += 1.days
            val nextDay = medicationViewModel(resumesDraft = true)
            assertEquals(LocalDate(2026, 11, 21), nextDay.uiState.value.form.startDate)

            nextDay.selectStartDate(today)
            timeProvider.instant += 1.days
            assertEquals(
                today,
                medicationViewModel(resumesDraft = true)
                    .uiState.value.form.startDate,
            )
        }

    @Test
    fun medication_keepsOtherBundleUntilSomethingIsWritten() =
        runTest {
            medicationViewModel(bundleName = "가상 묶음").add(daily)

            val other = medicationViewModel(bundleName = "다른 묶음")
            assertFalse(other.uiState.value.isDraftRestored)
            other.openCalendar()
            other.closeCalendar()

            assertEquals(
                listOf(daily),
                medicationViewModel(resumesDraft = true)
                    .uiState.value.form.medications,
            )
        }

    @Test
    fun medication_withoutInputToResume_returns() =
        runTest(UnconfinedTestDispatcher()) {
            assertEquals(MedicationConfirmEvent.NothingToResume, medicationViewModel(resumesDraft = true).events.first())
        }

    @Test
    fun editingSavedBundle_leavesNoInput() =
        runTest {
            val saved = bundles.getBundles().getOrNull()!!.first()

            medicationViewModel(editingBundleId = saved.id).changeBundleName("고친 이름")

            assertTrue(storage.drafts.isEmpty())
        }

    @Test
    fun registerScreens_askOnceAndStartNewDeletesInput() =
        runTest {
            medicationViewModel(bundleName = "가상 묶음").add(daily)
            val register = MedicationRegisterViewModel(testInputDraftSaver(storage))
            val questionnaire =
                CurrentMedicationViewModel(
                    FakeQuestionnaireRepository(medicationStore),
                    bundles,
                    timeProvider,
                    testInputDraftSaver(storage),
                )

            questionnaire.checkDraft()
            assertTrue(questionnaire.uiState.value.isResumeDialogOpen)
            questionnaire.dismissResumeDialog()
            questionnaire.checkDraft()
            assertFalse(questionnaire.uiState.value.isResumeDialogOpen)
            assertTrue(InputDraftKey.Medication in storage.drafts)

            register.checkDraft()
            assertTrue(register.uiState.value.isResumeDialogOpen)
            register.startNew()
            assertFalse(register.uiState.value.isResumeDialogOpen)
            assertTrue(storage.drafts.isEmpty())
        }
}
