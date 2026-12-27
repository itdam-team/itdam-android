package com.itdam.app.feature.visit

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeVisitRepository
import com.itdam.app.domain.model.VisitCard
import com.itdam.app.domain.model.VisitSchedule
import com.itdam.app.domain.repository.VisitRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
class VisitSelectViewModelTest {
    // 앱 기준 시간대로 2026-11-20 10:00, mock 저장소는 다가오는 진료 둘(11-22 · 12-06)과 지난 진료 둘로 시작
    private val timeProvider = FixedTimeProvider(Instant.parse("2026-11-20T01:00:00Z"))
    private val repository = SwitchableVisitRepository(FakeVisitRepository(timeProvider))
    private val viewModel = VisitSelectViewModel(visitRepository = repository, timeProvider = timeProvider)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun load_showsUpcomingVisitsWithTodayFirst() =
        runTest {
            repository.createVisitSchedule(VisitSchedule(hospitalText = "예시피부과", date = LocalDate(2026, 11, 20)))

            viewModel.load()

            assertEquals(
                listOf("예시피부과", "예시내과", "예시안과"),
                viewModel.uiState.value.visits
                    ?.map { it.hospitalName },
            )
        }

    @Test
    fun load_isEmptyListWhenNoVisitLeft() =
        runTest {
            repository.deleteVisitSchedule("sample-visit-1")
            repository.deleteVisitSchedule("sample-visit-2")

            viewModel.load()

            assertEquals(emptyList(), viewModel.uiState.value.visits)
            assertFalse(viewModel.uiState.value.isLoadFailed)
        }

    @Test
    fun load_firstFailureShowsRetryThenRecovers() {
        repository.isFailing = true
        viewModel.load()

        assertTrue(viewModel.uiState.value.isLoadFailed)
        assertNull(viewModel.uiState.value.visits)

        repository.isFailing = false
        viewModel.load()

        assertFalse(viewModel.uiState.value.isLoadFailed)
        assertEquals(
            2,
            viewModel.uiState.value.visits
                ?.size,
        )
    }

    @Test
    fun load_failureAfterSuccessKeepsList() {
        viewModel.load()
        repository.isFailing = true

        viewModel.load()

        assertFalse(viewModel.uiState.value.isLoadFailed)
        assertEquals(
            2,
            viewModel.uiState.value.visits
                ?.size,
        )
    }

    @Test
    fun load_updatesTodayAfterMidnight() {
        viewModel.load()
        timeProvider.instant = Instant.parse("2026-11-22T01:00:00Z")

        viewModel.load()

        assertEquals(LocalDate(2026, 11, 22), viewModel.uiState.value.today)
    }

    @Test
    fun lateResultOfPreviousLoad_isIgnored() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            repository.gate = gate
            viewModel.load()

            // 앞의 조회가 끝나기 전에 진료 하나를 지우고 새로 조회
            repository.gate = null
            repository.deleteVisitSchedule("sample-visit-1")
            viewModel.load()
            gate.complete(Unit)

            assertEquals(
                listOf("예시안과"),
                viewModel.uiState.value.visits
                    ?.map { it.hospitalName },
            )
        }
}

/** 다가오는 진료 조회를 실패로 바꾸거나, [gate]가 열릴 때까지 응답을 늦출 수 있는 mock 저장소 */
internal class SwitchableVisitRepository(
    private val delegate: VisitRepository,
) : VisitRepository by delegate {
    var isFailing = false
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun getUpcomingVisitCards(): ApiResult<List<VisitCard>> {
        val result = if (isFailing) ApiResult.UnknownError(IllegalStateException("조회 실패")) else delegate.getUpcomingVisitCards()
        gate?.await()
        return result
    }
}
