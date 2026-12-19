package com.itdam.app.feature.visit

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeShareLinkRepository
import com.itdam.app.domain.model.ShareLinkIssue
import com.itdam.app.domain.repository.ShareLinkRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class QrShortcutViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val timeProvider = FixedTimeProvider(Instant.parse("2026-11-20T01:00:00Z"))
    private val fakeRepository = FakeShareLinkRepository(timeProvider)
    private val repository = CountingShareLinkRepository(fakeRepository)
    private val viewModel = QrShortcutViewModel(shareLinkRepository = repository, timeProvider = timeProvider)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun issuedUrl(): String = assertIs<ShareLinkIssue.Issued>(viewModel.uiState.value.issue).link.url

    @Test
    fun open_issuesLinkAndShowsQr() =
        runTest(dispatcher) {
            viewModel.open()

            assertTrue(viewModel.uiState.value.isOpen)
            assertFalse(viewModel.uiState.value.isLoading)
            assertTrue(issuedUrl().startsWith("https://itdam.example/r/"))
            viewModel.close()
        }

    @Test
    fun whileOpen_reissuesWhenLinkExpires() =
        runTest(dispatcher) {
            viewModel.open()
            val first = issuedUrl()

            advanceTimeBy(LINK_TTL - 1.seconds)
            assertEquals(first, issuedUrl())

            advanceTimeBy(2.seconds)
            assertNotEquals(first, issuedUrl())
            assertEquals(2, repository.issueCount)
            viewModel.close()
        }

    @Test
    fun close_stopsReissuing() =
        runTest(dispatcher) {
            viewModel.open()
            viewModel.close()

            advanceTimeBy(LINK_TTL * 2)

            assertFalse(viewModel.uiState.value.isOpen)
            assertNull(viewModel.uiState.value.issue)
            assertEquals(1, repository.issueCount)
        }

    @Test
    fun withoutConsent_showsGuideInsteadOfQr() =
        runTest(dispatcher) {
            fakeRepository.hasDoctorViewConsent = false

            viewModel.open()

            assertEquals(ShareLinkIssue.ConsentRequired, viewModel.uiState.value.issue)
            viewModel.close()
        }

    @Test
    fun failure_showsRetryAndRetryIssuesAgain() =
        runTest(dispatcher) {
            repository.fails = true
            viewModel.open()
            assertTrue(viewModel.uiState.value.isLoadFailed)

            repository.fails = false
            viewModel.retry()

            assertFalse(viewModel.uiState.value.isLoadFailed)
            assertTrue(issuedUrl().isNotEmpty())
            viewModel.close()
        }

    /** 발급 횟수를 세고 실패를 흉내 내는 저장소 */
    private class CountingShareLinkRepository(
        private val delegate: ShareLinkRepository,
    ) : ShareLinkRepository {
        var issueCount = 0
        var fails = false

        override suspend fun issueShareLink(): ApiResult<ShareLinkIssue> {
            if (fails) return ApiResult.NetworkError(IllegalStateException("연결 실패"))
            issueCount++
            return delegate.issueShareLink()
        }
    }

    private companion object {
        // mock 저장소의 링크 유효 시간 10분
        val LINK_TTL = 10.minutes
    }
}
