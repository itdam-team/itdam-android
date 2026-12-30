package com.itdam.app.feature.visit

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeVisitRepository
import com.itdam.app.domain.model.VisitCard
import com.itdam.app.domain.model.VisitSchedule
import com.itdam.app.domain.repository.VisitRepository
import com.itdam.app.domain.rule.VisitListTab
import com.itdam.app.domain.rule.VisitPeriod
import com.itdam.app.domain.rule.isPast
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
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class VisitListViewModelTest {
    // 앱 기준 시간대로 2026-11-20 10:00, mock 저장소는 다가오는 진료 둘과 지난 진료 둘로 시작
    private val timeProvider = FixedTimeProvider(Instant.parse("2026-11-20T01:00:00Z"))
    private val repository = FakeVisitRepository(timeProvider)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun loadedViewModel() = VisitListViewModel(visitRepository = repository, timeProvider = timeProvider).apply { load() }

    @Test
    fun load_showsUpcomingThenPast() {
        val state = loadedViewModel().uiState.value

        assertFalse(state.isLoading)
        assertEquals(listOf(false, false, true, true), state.result.cards.map { it.isPast })
        assertEquals(2, state.result.upcomingCount)
        assertEquals(2, state.result.pastCount)
    }

    @Test
    fun selectTab_showsOnlyThatTab() {
        val viewModel = loadedViewModel()

        viewModel.selectTab(VisitListTab.PAST)

        assertTrue(
            viewModel.uiState.value.result.cards
                .all { it.isPast },
        )
        assertEquals(2, viewModel.uiState.value.result.cards.size)
    }

    @Test
    fun selectPeriod_appliesAndClosesSheet() {
        val viewModel = loadedViewModel()
        viewModel.openPeriodSheet()
        assertTrue(viewModel.uiState.value.isPeriodSheetOpen)

        viewModel.selectPeriod(VisitPeriod.THIS_MONTH)

        val state = viewModel.uiState.value
        assertFalse(state.isPeriodSheetOpen)
        assertEquals(VisitPeriod.THIS_MONTH, state.period)
        // 이번 달(11월)에는 11-22 다가오는 진료 하나와 지난 진료 없음
        assertEquals(1, state.result.upcomingCount)
        assertEquals(0, state.result.pastCount)
    }

    @Test
    fun closePeriodSheet_keepsPeriod() {
        val viewModel = loadedViewModel()
        viewModel.openPeriodSheet()

        viewModel.closePeriodSheet()

        assertFalse(viewModel.uiState.value.isPeriodSheetOpen)
        assertEquals(VisitPeriod.ALL, viewModel.uiState.value.period)
    }

    @Test
    fun load_againReflectsScheduleSavedElsewhere() =
        runTest {
            val viewModel = loadedViewModel()
            repository.createVisitSchedule(VisitSchedule(hospitalText = "예시피부과", date = LocalDate(2026, 11, 25)))

            viewModel.load()

            assertTrue(
                viewModel.uiState.value.result.cards
                    .any { it.hospitalName == "예시피부과" },
            )
            assertEquals(3, viewModel.uiState.value.result.upcomingCount)
        }

    @Test
    fun lateFailureOfPreviousLoad_keepsLoadedList() {
        val cards = CardsRepository()
        val viewModel = VisitListViewModel(visitRepository = cards, timeProvider = timeProvider)
        val lateAnswer = CompletableDeferred<ApiResult<List<VisitCard>>>()
        cards.answer = { lateAnswer.await() }
        viewModel.load()

        cards.answer = { repository.getAllVisitCards() }
        viewModel.load()
        lateAnswer.complete(ApiResult.NetworkError(IllegalStateException()))

        val state = viewModel.uiState.value
        assertFalse(state.isLoadFailed)
        assertEquals(4, state.result.cards.size)
    }

    @Test
    fun lateResultOfPreviousLoad_isIgnored() =
        runTest {
            val cards = CardsRepository()
            val viewModel = VisitListViewModel(visitRepository = cards, timeProvider = timeProvider)
            val oldResult = repository.getAllVisitCards()
            val lateAnswer = CompletableDeferred<ApiResult<List<VisitCard>>>()
            cards.answer = { lateAnswer.await() }
            viewModel.load()

            // 앞의 조회가 끝나기 전에 진료 하나를 지우고 새로 조회
            repository.deleteVisitSchedule("sample-visit-1")
            cards.answer = { repository.getAllVisitCards() }
            viewModel.load()
            lateAnswer.complete(oldResult)

            assertEquals(3, viewModel.uiState.value.result.cards.size)
        }

    @Test
    fun reloadFailureAfterEmptyList_keepsEmptyList() {
        val cards = CardsRepository()
        val viewModel = VisitListViewModel(visitRepository = cards, timeProvider = timeProvider)
        cards.answer = { ApiResult.Success(emptyList()) }
        viewModel.load()

        cards.answer = { ApiResult.NetworkError(IllegalStateException()) }
        viewModel.load()

        val state = viewModel.uiState.value
        assertFalse(state.isLoadFailed)
        assertFalse(state.isLoading)
        assertEquals(emptyList(), state.cards)
    }

    @Test
    fun firstLoadFailure_showsRetryThenRecovers() {
        val cards = CardsRepository()
        val viewModel = VisitListViewModel(visitRepository = cards, timeProvider = timeProvider)
        cards.answer = { ApiResult.NetworkError(IllegalStateException()) }
        viewModel.load()
        assertTrue(viewModel.uiState.value.isLoadFailed)

        cards.answer = { repository.getAllVisitCards() }
        viewModel.load()

        assertFalse(viewModel.uiState.value.isLoadFailed)
        assertEquals(4, viewModel.uiState.value.result.cards.size)
    }

    /** 전체 진료 조회의 결과를 테스트마다 [answer]로 바꾸는 저장소 */
    private inner class CardsRepository : VisitRepository by repository {
        lateinit var answer: suspend () -> ApiResult<List<VisitCard>>

        override suspend fun getAllVisitCards(): ApiResult<List<VisitCard>> = answer()
    }
}
