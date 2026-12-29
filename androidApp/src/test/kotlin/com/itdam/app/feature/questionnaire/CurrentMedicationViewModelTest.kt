package com.itdam.app.feature.questionnaire

import com.itdam.app.core.error.ApiError
import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeMedicationBundleRepository
import com.itdam.app.data.fake.FakeMedicationStore
import com.itdam.app.data.fake.FakeQuestionnaireRepository
import com.itdam.app.domain.model.EnvelopeReading
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationBundleInput
import com.itdam.app.domain.model.MedicationInput
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.repository.MedicationBundleRepository
import com.itdam.app.domain.repository.QuestionnaireRepository
import com.itdam.app.domain.rule.MedicationLimits
import com.itdam.app.feature.medication.CapturedEnvelope
import com.itdam.app.feature.testInputDraftSaver
import kotlinx.coroutines.CompletableDeferred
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class CurrentMedicationViewModelTest {
    private val timeProvider = FixedTimeProvider(Instant.parse("2026-12-22T01:00:00Z"))
    private val store = FakeMedicationStore(timeProvider)
    private val questionnaire = FakeQuestionnaireRepository(store)
    private val bundles = FakeMedicationBundleRepository(store)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(
        questionnaireRepository: QuestionnaireRepository = questionnaire,
        bundleRepository: MedicationBundleRepository = bundles,
    ) = CurrentMedicationViewModel(questionnaireRepository, bundleRepository, timeProvider, testInputDraftSaver())

    /** 가상 약봉투를 모두 지워 등록한 약이 없는 상태로 만듦 */
    private suspend fun deleteAllBundles() {
        bundles
            .getBundles()
            .getOrNull()
            .orEmpty()
            .forEach { bundles.deleteBundle(it.id) }
    }

    /** 12월 6일부터 먹는 약봉투 등록, [days]는 든 약마다의 투약일수이고 계속 먹는 약이면 null */
    private suspend fun registerBundle(
        name: String,
        days: List<Int?> = listOf(null),
    ): MedicationBundle =
        assertNotNull(
            bundles
                .createBundle(
                    MedicationBundleInput(
                        name = name,
                        startDate = LocalDate(2026, 12, 6),
                        isNotificationEnabled = false,
                        medications =
                            days.map {
                                MedicationInput(name = "가상약X정", dose = "1정", timeSlots = setOf(MedicationTimeSlot.MORNING), days = it)
                            },
                    ),
                ).getOrNull(),
        )

    private suspend fun savedAnswer() = questionnaire.getCurrentMedicationAnswer().getOrNull()

    @Test
    fun insertingIntoFullBundleName_keepsWrittenName() {
        val viewModel = viewModel()
        val full = "가".repeat(MedicationLimits.BUNDLE_NAME_MAX_LENGTH - 1) + "끝"

        listOf(full, "새$full").forEach(viewModel::changeBundleName)

        assertEquals(full, viewModel.uiState.value.bundleName)
    }

    @Test
    fun open_withBundles_selectsYesWithoutAskingOnLeave() =
        runTest {
            val unanswered = viewModel()
            questionnaire.skip(QuestionnaireItem.CURRENT_MEDICATION)
            val skipped = viewModel()

            listOf(unanswered, skipped).forEach { viewModel ->
                val state = viewModel.uiState.value
                assertEquals(PresenceAnswer.YES, state.presence)
                assertTrue(state.bundles.isNotEmpty())
                assertTrue(state.canGoNext)
                assertFalse(viewModel.requestLeave())
            }
        }

    @Test
    fun open_withoutBundles_selectsYesUnlessNoIsSaved() =
        runTest {
            deleteAllBundles()
            val unanswered = viewModel()
            questionnaire.skip(QuestionnaireItem.CURRENT_MEDICATION)
            val skipped = viewModel()
            // 약을 모두 지워 [있어요] 답만 남은 경우
            questionnaire.saveCurrentMedicationAnswer(PresenceAnswer.YES)
            val yesOnly = viewModel()

            listOf(unanswered, skipped, yesOnly).forEach { viewModel ->
                assertEquals(PresenceAnswer.YES, viewModel.uiState.value.presence)
                assertFalse(viewModel.uiState.value.canGoNext)
                // 고친 것이 없으면 묻지 않고 나감
                assertFalse(viewModel.requestLeave())
            }

            questionnaire.saveCurrentMedicationAnswer(PresenceAnswer.NO)
            assertEquals(PresenceAnswer.NO, viewModel().uiState.value.presence)
        }

    @Test
    fun yesWithoutBundles_blocksNextWithReason() =
        runTest {
            deleteAllBundles()
            val viewModel = viewModel()

            viewModel.selectPresence(PresenceAnswer.YES)
            assertFalse(viewModel.uiState.value.canGoNext)
            assertNotNull(viewModel.uiState.value.blockedReason)

            viewModel.selectPresence(PresenceAnswer.NO)
            assertTrue(viewModel.uiState.value.canGoNext)
            assertNull(viewModel.uiState.value.blockedReason)
        }

    @Test
    fun bundleName_isRequiredAndLimited() {
        val viewModel = viewModel()
        assertFalse(viewModel.uiState.value.canRegister)

        viewModel.changeBundleName("  ")
        assertFalse(viewModel.uiState.value.canRegister)

        viewModel.changeBundleName("가".repeat(MedicationLimits.BUNDLE_NAME_MAX_LENGTH + 5))
        assertTrue(viewModel.uiState.value.canRegister)
        assertEquals(MedicationLimits.BUNDLE_NAME_MAX_LENGTH, viewModel.uiState.value.bundleName.length)
    }

    @Test
    fun registeredBundle_stacksCardAndNeedsNoLeaveConfirm() =
        runTest {
            deleteAllBundles()
            val viewModel = viewModel()
            viewModel.selectPresence(PresenceAnswer.YES)
            viewModel.changeBundleName("감기약")

            viewModel.onBundleSaved(registerBundle("감기약"))

            val state = viewModel.uiState.value
            assertEquals(listOf("감기약"), state.bundles.map { it.name })
            assertEquals("", state.bundleName)
            assertTrue(state.canGoNext)
            // 약을 등록하면 답도 함께 저장됨
            assertFalse(viewModel.requestLeave())
        }

    @Test
    fun bundleAlreadyStacked_isNotStackedAgain() =
        runTest {
            val viewModel = viewModel()
            val bundle = registerBundle("감기약")

            repeat(2) { viewModel.onBundleSaved(bundle) }

            assertEquals(
                1,
                viewModel.uiState.value.bundles
                    .count { it.id == bundle.id },
            )
        }

    @Test
    fun editedAndDeletedBundles_updateCardsAndKeepName() =
        runTest {
            deleteAllBundles()
            val cold = registerBundle("감기약")
            val pressure = registerBundle("혈압약")
            val viewModel = viewModel()
            viewModel.changeBundleName("적던 이름")

            viewModel.onBundleUpdated(cold.copy(name = "바꾼 이름"))
            viewModel.onBundleDeleted(pressure.id)

            assertEquals(
                listOf("바꾼 이름"),
                viewModel.uiState.value.bundles
                    .map { it.name },
            )
            assertEquals("적던 이름", viewModel.uiState.value.bundleName)
        }

    @Test
    fun result_whileStillLoading_reloadsBundles() =
        runTest {
            val firstLoad = CompletableDeferred<Unit>()
            var loadCount = 0
            // 첫 조회는 끝나지 않고 다음 조회부터 바로 끝나는 저장소
            val slowRepository =
                object : MedicationBundleRepository by bundles {
                    override suspend fun getBundles(): ApiResult<List<MedicationBundle>> {
                        if (loadCount++ == 0) firstLoad.await()
                        return bundles.getBundles()
                    }
                }
            val viewModel = viewModel(bundleRepository = slowRepository)
            assertEquals(LoadState.Loading, viewModel.uiState.value.loadState)

            viewModel.onBundleSaved(registerBundle("새 약봉투"))

            assertEquals(LoadState.Loaded, viewModel.uiState.value.loadState)
            assertEquals(
                1,
                viewModel.uiState.value.bundles
                    .count { it.name == "새 약봉투" },
            )
        }

    @Test
    fun leave_asksWhenNameIsWrittenOrAllBundlesAreDeleted() =
        runTest {
            deleteAllBundles()
            val bundle = registerBundle("감기약")
            val viewModel = viewModel()

            viewModel.changeBundleName("혈압약")
            assertTrue(viewModel.requestLeave())
            viewModel.dismissLeaveDialog()
            assertFalse(viewModel.uiState.value.isLeaveDialogOpen)

            viewModel.changeBundleName("")
            assertFalse(viewModel.requestLeave())

            viewModel.onBundleDeleted(bundle.id)
            assertEquals(PresenceAnswer.YES, viewModel.uiState.value.presence)
            assertTrue(viewModel.requestLeave())
        }

    @Test
    fun selectingNo_withBundles_asksBeforeDeleting() {
        val viewModel = viewModel()

        viewModel.selectPresence(PresenceAnswer.NO)
        assertTrue(viewModel.uiState.value.isClearDialogOpen)

        viewModel.dismissClearBundles()
        val state = viewModel.uiState.value
        assertFalse(state.isClearDialogOpen)
        assertEquals(PresenceAnswer.YES, state.presence)
        assertTrue(state.bundles.isNotEmpty())
    }

    @Test
    fun confirmingClear_deletesBundlesAndSavesNo() =
        runTest {
            val viewModel = viewModel()
            viewModel.selectPresence(PresenceAnswer.NO)

            viewModel.confirmClearBundles()

            val state = viewModel.uiState.value
            assertEquals(PresenceAnswer.NO, state.presence)
            assertTrue(state.bundles.isEmpty())
            assertFalse(state.isSaving)
            assertEquals(emptyList(), bundles.getBundles().getOrNull())
            assertEquals(PresenceAnswer.NO, savedAnswer())
            assertFalse(viewModel.requestLeave())
        }

    @Test
    fun whileClearing_ignoresLeaveAnswerAndSecondDelete() =
        runTest {
            val response = CompletableDeferred<Unit>()
            var clearCount = 0
            // 삭제 요청의 응답이 늦는 저장소
            val slowRepository =
                object : QuestionnaireRepository by questionnaire {
                    override suspend fun clearCurrentMedications(): ApiResult<Unit> {
                        clearCount++
                        response.await()
                        return questionnaire.clearCurrentMedications()
                    }
                }
            val viewModel = viewModel(questionnaireRepository = slowRepository)
            viewModel.confirmClearBundles()
            val saving = viewModel.uiState.value
            assertTrue(saving.isSaving)

            // 참이면 화면에 머묾
            assertTrue(viewModel.requestLeave())
            viewModel.selectPresence(PresenceAnswer.NO)
            viewModel.confirmClearBundles()
            viewModel.goNext()
            viewModel.skip()
            assertEquals(saving, viewModel.uiState.value)

            response.complete(Unit)

            assertEquals(1, clearCount)
            assertFalse(viewModel.uiState.value.isSaving)
            assertEquals(PresenceAnswer.NO, viewModel.uiState.value.presence)
            assertEquals(PresenceAnswer.NO, savedAnswer())
            assertFalse(viewModel.requestLeave())
        }

    @Test
    fun endedBundles_areOnlyThoseWhoseMedicationsAllEnded() =
        runTest {
            deleteAllBundles()
            // 오늘은 12월 22일, 12월 6일부터 7일분은 12월 12일에 끝남
            val ended = registerBundle("끝난 약봉투", listOf(7))
            registerBundle("일부만 끝난 약봉투", listOf(7, null))
            registerBundle("오늘 끝나는 약봉투", listOf(17))
            questionnaire.saveCurrentMedicationAnswer(PresenceAnswer.NO)

            val viewModel = viewModel()

            assertEquals(setOf(ended.id), viewModel.uiState.value.endedBundleIds)
            // 끝난 약만 남아도 등록한 약봉투가 있으면 [있어요]로 엶
            viewModel.uiState.value.bundles
                .filterNot { it.id == ended.id }
                .forEach { bundles.deleteBundle(it.id) }
            assertEquals(PresenceAnswer.YES, viewModel().uiState.value.presence)
        }

    @Test
    fun clearFailure_keepsBundlesAndYes() =
        runTest {
            val sampleBundles = bundles.getBundles().getOrNull().orEmpty()
            val failing =
                object : QuestionnaireRepository by questionnaire {
                    override suspend fun clearCurrentMedications(): ApiResult<Unit> = ApiResult.NetworkError(IllegalStateException())
                }
            val viewModel = viewModel(questionnaireRepository = failing)

            viewModel.confirmClearBundles()

            assertEquals(CurrentMedicationEvent.SaveFailed, viewModel.events.first())
            assertEquals(PresenceAnswer.YES, viewModel.uiState.value.presence)
            assertEquals(sampleBundles, viewModel.uiState.value.bundles)
            assertFalse(viewModel.uiState.value.isSaving)
        }

    /** 등록한 약봉투가 있으면 [없어요]를 거절하는 서버 */
    private fun rejectingQuestionnaire() =
        object : QuestionnaireRepository by questionnaire {
            override suspend fun saveCurrentMedicationAnswer(presence: PresenceAnswer): ApiResult<Unit> =
                if (presence == PresenceAnswer.NO &&
                    bundles
                        .getBundles()
                        .getOrNull()
                        .orEmpty()
                        .isNotEmpty()
                ) {
                    ApiResult.ServerError(ApiError(ApiError.BUNDLES_EXIST, ""), httpStatus = 409)
                } else {
                    questionnaire.saveCurrentMedicationAnswer(presence)
                }
        }

    @Test
    fun noRejectedByUnseenBundle_asksToClearAndCanSave() =
        runTest {
            deleteAllBundles()
            val viewModel = viewModel(questionnaireRepository = rejectingQuestionnaire())
            // 화면을 연 뒤 다른 기기에서 등록
            val unseen = registerBundle("다른 기기 약")
            viewModel.selectPresence(PresenceAnswer.NO)

            viewModel.goNext()
            val state = viewModel.uiState.value
            assertTrue(state.isClearDialogOpen)
            assertEquals(listOf(unseen), state.bundles)
            assertFalse(state.isSaving)

            viewModel.confirmClearBundles()
            assertTrue(assertNotNull(bundles.getBundles().getOrNull()).isEmpty())
            viewModel.goNext()
            // 거절됐을 때 저장 실패를 알리지 않아 첫 알림이 저장
            assertEquals(CurrentMedicationEvent.Saved, viewModel.events.first())
            assertEquals(PresenceAnswer.NO, savedAnswer())
        }

    @Test
    fun noRejectedByUnseenBundle_cancelShowsBundleWithYes() =
        runTest {
            deleteAllBundles()
            val viewModel = viewModel(questionnaireRepository = rejectingQuestionnaire())
            val unseen = registerBundle("다른 기기 약")
            viewModel.selectPresence(PresenceAnswer.NO)
            viewModel.goNext()

            viewModel.dismissClearBundles()

            val state = viewModel.uiState.value
            assertEquals(PresenceAnswer.YES, state.presence)
            assertEquals(listOf(unseen), state.bundles)
            assertTrue(state.canGoNext)
            assertFalse(viewModel.requestLeave())
        }

    @Test
    fun noRejectedByUnseenBundle_withoutBundleList_notifiesFailure() =
        runTest {
            deleteAllBundles()
            var isFailing = false
            val flaky =
                object : MedicationBundleRepository by bundles {
                    override suspend fun getBundles(): ApiResult<List<MedicationBundle>> =
                        if (isFailing) ApiResult.NetworkError(IllegalStateException()) else bundles.getBundles()
                }
            val viewModel = viewModel(questionnaireRepository = rejectingQuestionnaire(), bundleRepository = flaky)
            registerBundle("다른 기기 약")
            viewModel.selectPresence(PresenceAnswer.NO)
            isFailing = true

            viewModel.goNext()

            assertEquals(CurrentMedicationEvent.SaveFailed, viewModel.events.first())
            assertEquals(PresenceAnswer.NO, viewModel.uiState.value.presence)
            assertFalse(viewModel.uiState.value.isClearDialogOpen)
        }

    @Test
    fun answerSaveFailure_keepsYesAndNotifies() =
        runTest {
            val failing =
                object : QuestionnaireRepository by questionnaire {
                    override suspend fun saveCurrentMedicationAnswer(presence: PresenceAnswer): ApiResult<Unit> =
                        ApiResult.NetworkError(IllegalStateException())
                }
            val viewModel = viewModel(questionnaireRepository = failing)

            viewModel.goNext()
            assertEquals(CurrentMedicationEvent.SaveFailed, viewModel.events.first())
            assertTrue(viewModel.uiState.value.canGoNext)
            assertEquals(PresenceAnswer.YES, viewModel.uiState.value.presence)
        }

    @Test
    fun skip_savesSkipped_andNext_savesAnswer() =
        runTest {
            val viewModel = viewModel()

            viewModel.skip()
            assertEquals(CurrentMedicationEvent.Skipped, viewModel.events.first())
            assertEquals(PresenceAnswer.SKIPPED, savedAnswer())

            viewModel.goNext()
            assertEquals(CurrentMedicationEvent.Saved, viewModel.events.first())
            assertEquals(PresenceAnswer.YES, savedAnswer())
        }

    @Test
    fun loadFailure_showsRetryAndRecovers() {
        var fails = true
        val flaky =
            object : MedicationBundleRepository by bundles {
                override suspend fun getBundles(): ApiResult<List<MedicationBundle>> =
                    if (fails) ApiResult.NetworkError(IllegalStateException()) else bundles.getBundles()
            }
        val viewModel = viewModel(bundleRepository = flaky)
        assertEquals(LoadState.LoadFailed, viewModel.uiState.value.loadState)

        fails = false
        viewModel.load()
        assertEquals(LoadState.Loaded, viewModel.uiState.value.loadState)
    }

    @Test
    fun envelope_isHeldUntilReleased() {
        val viewModel = viewModel()
        val envelope =
            CapturedEnvelope(
                reading = EnvelopeReading(dispensingDate = null, medications = emptyList()),
                capturedOn = LocalDate(2026, 12, 22),
            )

        viewModel.holdEnvelope(envelope)
        assertEquals(envelope, viewModel.capturedEnvelope)

        viewModel.releaseEnvelope()
        assertNull(viewModel.capturedEnvelope)
    }

    @Test
    fun savingWithLeaveDialogOpen_isIgnoredUntilDismissed() =
        runTest {
            deleteAllBundles()
            val viewModel = viewModel()
            viewModel.selectPresence(PresenceAnswer.NO)
            viewModel.requestLeave()
            val asking = viewModel.uiState.value
            assertTrue(asking.isLeaveDialogOpen)

            viewModel.goNext()
            viewModel.skip()
            assertEquals(asking, viewModel.uiState.value)

            viewModel.dismissLeaveDialog()
            viewModel.goNext()

            assertEquals(CurrentMedicationEvent.Saved, viewModel.events.first())
        }

    @Test
    fun savingWithClearDialogOpen_isIgnoredUntilDismissed() =
        runTest {
            // 저장과 건너뛰기를 처리하는 동안에 머무는 저장소
            val slowRepository =
                object : QuestionnaireRepository by questionnaire {
                    override suspend fun saveCurrentMedicationAnswer(presence: PresenceAnswer): ApiResult<Unit> = awaitCancellation()
                }
            val viewModel = viewModel(questionnaireRepository = slowRepository)
            viewModel.selectPresence(PresenceAnswer.NO)
            val asking = viewModel.uiState.value
            assertTrue(asking.isClearDialogOpen)

            viewModel.goNext()
            viewModel.skip()
            assertEquals(asking, viewModel.uiState.value)

            viewModel.dismissClearBundles()
            viewModel.goNext()

            assertTrue(viewModel.uiState.value.isSaving)
        }

    @Test
    fun bundleNameWhileSaving_isIgnored() =
        runTest {
            val slowRepository =
                object : QuestionnaireRepository by questionnaire {
                    override suspend fun saveCurrentMedicationAnswer(presence: PresenceAnswer): ApiResult<Unit> = awaitCancellation()
                }
            val viewModel = viewModel(questionnaireRepository = slowRepository)
            viewModel.goNext()
            assertTrue(viewModel.uiState.value.isSaving)

            viewModel.changeBundleName("저장 중에 적은 이름")

            assertEquals("", viewModel.uiState.value.bundleName)
        }
}
