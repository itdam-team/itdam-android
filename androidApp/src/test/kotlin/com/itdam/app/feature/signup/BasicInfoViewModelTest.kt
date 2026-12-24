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
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
            val viewModel = BasicInfoViewModel(slowRepository, timeProvider)
            viewModel.changeForm { it.copy(name = "가상 이름", gender = Gender.FEMALE) }
            viewModel.selectBirthDate(birthDate)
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
}
