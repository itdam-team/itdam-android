package com.itdam.app.feature.signup

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeAccount
import com.itdam.app.data.fake.FakeSignupRepository
import com.itdam.app.domain.model.AboBloodType
import com.itdam.app.domain.model.BasicInfo
import com.itdam.app.domain.model.Gender
import com.itdam.app.domain.model.RhType
import com.itdam.app.domain.repository.SignupRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class BasicInfoViewModelTest {
    private val repository = FakeSignupRepository(FakeAccount())
    private val timeProvider = FixedTimeProvider(Instant.parse("2026-11-20T01:00:00Z"))
    private val birthDate = LocalDate(year = 1980, month = 1, day = 1)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun overlappingInputs_keepEveryChangeAndAreSaved() =
        runTest {
            val viewModel = BasicInfoViewModel(repository, timeProvider)

            // 화면이 다시 그려지기 전에 여러 칸의 입력이 잇달아 들어온 경우
            viewModel.changeForm { it.copy(name = "가상 이름") }
            viewModel.selectBirthDate(birthDate)
            viewModel.changeForm { it.copy(gender = Gender.FEMALE) }
            viewModel.changeForm { it.withToggledRhType(RhType.POSITIVE) }
            viewModel.changeForm { it.withToggledAboBloodType(AboBloodType.O) }
            viewModel.submit()

            assertEquals(BasicInfoEvent.Saved, viewModel.events.first())
            assertEquals(
                BasicInfo("가상 이름", birthDate, Gender.FEMALE, AboBloodType.O, RhType.POSITIVE),
                repository.getBasicInfo().getOrNull(),
            )
        }

    @Test
    fun leavingWhileSaving_isIgnoredUntilTheSaveFails() =
        runTest {
            val response = CompletableDeferred<ApiResult<Unit>>()
            // 저장 응답이 늦는 저장소
            val slowRepository =
                object : SignupRepository by repository {
                    override suspend fun saveBasicInfo(info: BasicInfo): ApiResult<Unit> = response.await()
                }
            val viewModel = filledViewModel(slowRepository)
            viewModel.submit()
            assertTrue(viewModel.uiState.value.isSaving)

            // 참이면 화면에 머묾
            assertTrue(viewModel.requestLeave())
            assertFalse(viewModel.uiState.value.isLeaveDialogOpen)

            response.complete(ApiResult.NetworkError(IllegalStateException()))

            assertEquals(BasicInfoEvent.SaveFailed, viewModel.events.first())
            assertTrue(viewModel.requestLeave())
            assertTrue(viewModel.uiState.value.isLeaveDialogOpen)
        }

    @Test
    fun inputWhileSaving_isIgnored() =
        runTest {
            val response = CompletableDeferred<ApiResult<Unit>>()
            // 저장 응답이 늦는 저장소
            val slowRepository =
                object : SignupRepository by repository {
                    override suspend fun saveBasicInfo(info: BasicInfo): ApiResult<Unit> = response.await()
                }
            val viewModel = filledViewModel(slowRepository)
            viewModel.submit()
            val saving = viewModel.uiState.value
            assertTrue(saving.isSaving)

            viewModel.changeForm { it.copy(name = "저장 중에 고친 이름") }
            viewModel.selectBirthDate(birthDate.plus(1, DateTimeUnit.DAY))
            viewModel.openCalendar()
            assertEquals(saving, viewModel.uiState.value)

            response.complete(ApiResult.NetworkError(IllegalStateException()))
            viewModel.changeForm { it.copy(name = "다시 고친 이름") }

            assertEquals("다시 고친 이름", viewModel.uiState.value.form.name)
        }

    @Test
    fun submitWithLeaveDialogOpen_isIgnoredUntilDismissed() =
        runTest {
            val viewModel = filledViewModel(repository)
            viewModel.requestLeave()

            viewModel.submit()

            assertTrue(viewModel.uiState.value.isLeaveDialogOpen)
            assertNull(repository.getBasicInfo().getOrNull())

            viewModel.dismissLeaveDialog()
            viewModel.submit()

            assertEquals(BasicInfoEvent.Saved, viewModel.events.first())
        }

    @Test
    fun leavingAfterSaving_asksOnlyWhenChangedAgain() =
        runTest {
            val viewModel = filledViewModel(repository)
            viewModel.submit()
            assertEquals(BasicInfoEvent.Saved, viewModel.events.first())

            // 다음 화면에서 돌아와 고치지 않고 나감
            assertFalse(viewModel.requestLeave())

            viewModel.changeForm { it.copy(name = "다시 고친 이름") }
            assertTrue(viewModel.requestLeave())
            assertTrue(viewModel.uiState.value.isLeaveDialogOpen)
        }

    private fun filledViewModel(signupRepository: SignupRepository) =
        BasicInfoViewModel(signupRepository, timeProvider).apply {
            changeForm { it.copy(name = "가상 이름", gender = Gender.FEMALE) }
            selectBirthDate(birthDate)
        }
}
