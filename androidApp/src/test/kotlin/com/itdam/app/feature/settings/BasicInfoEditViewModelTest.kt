package com.itdam.app.feature.settings

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeAccount
import com.itdam.app.data.fake.FakeAuthRepository
import com.itdam.app.data.fake.FakeSignupRepository
import com.itdam.app.domain.model.AboBloodType
import com.itdam.app.domain.model.BasicInfo
import com.itdam.app.domain.model.Gender
import com.itdam.app.domain.model.LoginProvider
import com.itdam.app.domain.model.SignupStage
import com.itdam.app.domain.repository.AuthRepository
import com.itdam.app.domain.repository.SignupRepository
import com.itdam.app.feature.MemoryInputDraftRepository
import com.itdam.app.feature.questionnaire.LoadState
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
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class BasicInfoEditViewModelTest {
    private val timeProvider = FixedTimeProvider(Instant.parse("2026-11-20T01:00:00Z"))
    private val account = FakeAccount().apply { changeStage(SignupStage.COMPLETED) }
    private val auth = FakeAuthRepository(account, MemoryInputDraftRepository())
    private val signup = FakeSignupRepository(account)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(
        signupRepository: SignupRepository = signup,
        authRepository: AuthRepository = auth,
    ) = BasicInfoEditViewModel(signupRepository = signupRepository, authRepository = authRepository, timeProvider = timeProvider)

    @Test
    fun open_fillsSavedValuesWithoutUnsavedChanges() {
        val state = viewModel().uiState.value

        assertEquals(LoadState.Loaded, state.loadState)
        assertEquals(account.basicInfo, state.form.toBasicInfo())
        assertFalse(state.hasUnsavedChanges)
        assertTrue(state.canSave)
    }

    @Test
    fun save_twice_storesOnceAndSendsSavedOnce() =
        runTest(UnconfinedTestDispatcher()) {
            var saveCount = 0
            val counting =
                object : SignupRepository by signup {
                    override suspend fun saveBasicInfo(info: BasicInfo): ApiResult<Unit> {
                        saveCount++
                        return signup.saveBasicInfo(info)
                    }
                }
            val viewModel = viewModel(signupRepository = counting)
            val events = mutableListOf<BasicInfoEditEvent>()
            backgroundScope.launch { viewModel.events.toList(events) }

            viewModel.changeForm { it.copy(name = "가상 이름") }
            viewModel.save()
            viewModel.save()

            assertEquals(1, saveCount)
            assertEquals(listOf<BasicInfoEditEvent>(BasicInfoEditEvent.Saved), events)
            assertEquals("가상 이름", signup.getBasicInfo().getOrNull()?.name)
        }

    @Test
    fun blankRequiredField_cannotSave() {
        val viewModel = viewModel()

        viewModel.changeForm { it.copy(name = " ") }

        assertFalse(viewModel.uiState.value.canSave)
    }

    @Test
    fun overlappingInputs_keepEveryChange() {
        val viewModel = viewModel()
        val saved = viewModel.uiState.value.form

        // 화면이 다시 그려지기 전에 이름과 칩 입력이 잇달아 들어온 경우
        viewModel.changeForm { it.copy(name = "가상 이름") }
        viewModel.changeForm { it.copy(gender = Gender.FEMALE) }
        viewModel.changeForm { it.withToggledAboBloodType(AboBloodType.O) }

        assertEquals(
            saved.copy(name = "가상 이름", gender = Gender.FEMALE, aboBloodType = AboBloodType.O),
            viewModel.uiState.value.form,
        )
    }

    @Test
    fun selectBirthDate_ignoresFutureDate() {
        val viewModel = viewModel()
        val before = viewModel.uiState.value.form.birthDate
        viewModel.openCalendar()

        viewModel.selectBirthDate(LocalDate(year = 2026, month = 11, day = 21))

        assertEquals(before, viewModel.uiState.value.form.birthDate)
        assertTrue(viewModel.uiState.value.isCalendarOpen)
    }

    @Test
    fun requestLeave_asksOnlyWhenChangedAndStaysWhileSaving() =
        runTest(UnconfinedTestDispatcher()) {
            val response = CompletableDeferred<Unit>()
            val slow =
                object : SignupRepository by signup {
                    override suspend fun saveBasicInfo(info: BasicInfo): ApiResult<Unit> {
                        response.await()
                        return ApiResult.NetworkError(IllegalStateException())
                    }
                }
            val viewModel = viewModel(signupRepository = slow)
            assertFalse(viewModel.requestLeave())

            viewModel.changeForm { it.copy(name = "가상 이름") }
            viewModel.save()
            assertTrue(viewModel.requestLeave())
            assertFalse(viewModel.uiState.value.isLeaveDialogOpen)

            response.complete(Unit)
            assertEquals(BasicInfoEditEvent.SaveFailed, viewModel.events.first())
            assertTrue(viewModel.requestLeave())
            assertTrue(viewModel.uiState.value.isLeaveDialogOpen)
            assertEquals("가상 이름", viewModel.uiState.value.form.name)
        }

    @Test
    fun logout_keepsBasicInfo() =
        runTest {
            val viewModel = viewModel()

            viewModel.requestAccountAction(AccountDialog.LOGOUT)
            assertEquals(AccountDialog.LOGOUT, viewModel.uiState.value.accountDialog)
            viewModel.logout()

            assertNull(viewModel.uiState.value.accountDialog)
            assertEquals(BasicInfoEditEvent.SignedOut, viewModel.events.first())
            assertEquals(ApiResult.Success(SignupStage.COMPLETED), auth.login(LoginProvider.KAKAO, "social-token"))
        }

    @Test
    fun withdraw_failureStaysAndCanBeTriedAgain() =
        runTest(UnconfinedTestDispatcher()) {
            var withdrawCount = 0
            var isFailing = true
            val flaky =
                object : AuthRepository by auth {
                    override suspend fun withdraw(): ApiResult<Unit> {
                        withdrawCount++
                        return if (isFailing) ApiResult.NetworkError(IllegalStateException()) else auth.withdraw()
                    }
                }
            val viewModel = viewModel(authRepository = flaky)
            val events = mutableListOf<BasicInfoEditEvent>()
            backgroundScope.launch { viewModel.events.toList(events) }

            viewModel.withdraw()
            isFailing = false
            viewModel.withdraw()
            // 탈퇴에 성공해 화면이 넘어가는 동안 또 누름
            viewModel.withdraw()

            assertEquals(2, withdrawCount)
            assertEquals(listOf(BasicInfoEditEvent.WithdrawFailed, BasicInfoEditEvent.SignedOut), events)
            assertNull(account.basicInfo)
        }

    @Test
    fun loadFailure_showsRetryAndRecovers() {
        var isFailing = true
        val flaky =
            object : SignupRepository by signup {
                override suspend fun getBasicInfo(): ApiResult<BasicInfo?> =
                    if (isFailing) ApiResult.NetworkError(IllegalStateException()) else signup.getBasicInfo()
            }
        val viewModel = viewModel(signupRepository = flaky)
        assertEquals(LoadState.LoadFailed, viewModel.uiState.value.loadState)
        assertFalse(viewModel.uiState.value.canSave)

        isFailing = false
        viewModel.load()

        assertEquals(LoadState.Loaded, viewModel.uiState.value.loadState)
    }

    @Test
    fun inputWhileSaving_isIgnored() =
        runTest {
            val viewModel = viewModel(signupRepository = neverRespondingRepository())
            viewModel.changeForm { it.copy(name = "가상 이름") }
            viewModel.save()
            val saving = viewModel.uiState.value
            assertTrue(saving.isSaving)

            viewModel.changeForm { it.copy(name = "저장 중에 고친 이름") }
            viewModel.selectBirthDate(LocalDate(year = 1990, month = 2, day = 3))
            viewModel.openCalendar()

            assertEquals(saving, viewModel.uiState.value)
        }

    @Test
    fun saveWithLeaveDialogOpen_isIgnoredUntilDismissed() =
        runTest {
            val viewModel = viewModel(signupRepository = neverRespondingRepository())
            viewModel.changeForm { it.copy(name = "가상 이름") }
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
    fun saveWithAccountDialogOpen_isIgnoredUntilDismissed() =
        runTest {
            AccountDialog.entries.forEach { dialog ->
                val viewModel = viewModel(signupRepository = neverRespondingRepository())
                viewModel.requestAccountAction(dialog)
                val asking = viewModel.uiState.value
                assertEquals(dialog, asking.accountDialog)

                viewModel.save()
                assertEquals(asking, viewModel.uiState.value)

                viewModel.dismissAccountDialog()
                viewModel.save()

                assertTrue(viewModel.uiState.value.isSaving)
            }
        }

    // 저장을 처리하는 동안에 머무는 저장소
    private fun neverRespondingRepository() =
        object : SignupRepository by signup {
            override suspend fun saveBasicInfo(info: BasicInfo): ApiResult<Unit> = awaitCancellation()
        }
}
