package com.itdam.app.feature.medication

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.DrugCandidate
import com.itdam.app.domain.repository.DrugSearchRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DrugSearchViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = RecordingRepository()
    private val viewModel = DrugSearchViewModel(repository)

    private val names: List<String>
        get() = viewModel.candidates.value.map { it.name }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.passTypingPause() {
        advanceTimeBy(TYPING_PAUSE_MILLIS)
        runCurrent()
    }

    @Test
    fun search_waitsUntilTypingPauses() =
        runTest(dispatcher) {
            listOf("가", "가상", "가상약").forEach {
                viewModel.search(it)
                advanceTimeBy(TYPING_PAUSE_MILLIS - 1)
            }
            assertTrue(repository.queries.isEmpty())

            passTypingPause()
            assertEquals(listOf("가상약"), repository.queries)
            assertEquals(listOf("가상약 후보"), names)
        }

    @Test
    fun shortName_clearsCandidatesWithoutSearching() =
        runTest(dispatcher) {
            viewModel.search("가상약")
            passTypingPause()

            viewModel.search("가")
            assertTrue(names.isEmpty())
            passTypingPause()
            assertEquals(1, repository.queries.size)
        }

    @Test
    fun failure_leavesNoCandidates() =
        runTest(dispatcher) {
            viewModel.search("가상약")
            passTypingPause()

            // 앞의 이름으로 찾은 후보도 남지 않음
            repository.result = { ApiResult.NetworkError(IllegalStateException()) }
            viewModel.search("가상약B")
            passTypingPause()
            assertTrue(names.isEmpty())
        }

    @Test
    fun lateResult_isIgnoredAfterClosingOrTypingAgain() =
        runTest(dispatcher) {
            val firstResponse = CompletableDeferred<Unit>()
            repository.beforeResult = { query -> if (query == "가상약A") firstResponse.await() }

            viewModel.search("가상약A")
            passTypingPause()
            viewModel.search("가상약B")
            passTypingPause()
            firstResponse.complete(Unit)
            runCurrent()
            assertEquals(listOf("가상약B 후보"), names)

            viewModel.search("가상약C")
            viewModel.close()
            passTypingPause()
            assertTrue(names.isEmpty())
            assertEquals(listOf("가상약A", "가상약B"), repository.queries)
        }

    @Test
    fun changedCandidates_settleBeforeAcceptingTaps() =
        runTest(dispatcher) {
            assertFalse(viewModel.isSettling.value)

            // 후보가 뜬 직후
            viewModel.search("가상약A")
            passTypingPause()
            assertTrue(viewModel.isSettling.value)
            advanceTimeBy(SETTLE_MILLIS)
            assertTrue(viewModel.isSettling.value)
            runCurrent()
            assertFalse(viewModel.isSettling.value)

            // 접힌 직후, 접힌 것을 또 접으면 시간을 다시 세지 않음
            viewModel.close()
            advanceTimeBy(SETTLE_MILLIS - 1)
            assertTrue(viewModel.isSettling.value)
            viewModel.close()
            advanceTimeBy(2)
            assertFalse(viewModel.isSettling.value)
        }

    @Test
    fun sameOrNoCandidates_doNotBlockTaps() =
        runTest(dispatcher) {
            val same = listOf(DrugCandidate(code = "1", name = "가상약A정", imageUrl = null))
            repository.result = { ApiResult.Success(same) }
            viewModel.search("가상약")
            passTypingPause()
            advanceTimeBy(SETTLE_MILLIS + 1)

            viewModel.search("가상약A")
            passTypingPause()
            assertFalse(viewModel.isSettling.value)

            viewModel.close()
            advanceTimeBy(SETTLE_MILLIS + 1)
            repository.result = { ApiResult.Success(emptyList()) }
            viewModel.search("없는 이름")
            passTypingPause()
            assertFalse(viewModel.isSettling.value)
        }

    private class RecordingRepository : DrugSearchRepository {
        val queries = mutableListOf<String>()
        var beforeResult: suspend (String) -> Unit = {}
        var result: (String) -> ApiResult<List<DrugCandidate>> = { query ->
            ApiResult.Success(listOf(DrugCandidate(code = query, name = "$query 후보", imageUrl = null)))
        }

        override suspend fun searchDrugs(query: String): ApiResult<List<DrugCandidate>> {
            queries += query
            beforeResult(query)
            return result(query)
        }
    }

    private companion object {
        /** 검색하기 전에 입력이 멈추기를 기다리는 시간 */
        const val TYPING_PAUSE_MILLIS = 300L

        /** 후보가 바뀐 뒤 누르기를 받지 않는 시간 */
        const val SETTLE_MILLIS = 500L
    }
}
