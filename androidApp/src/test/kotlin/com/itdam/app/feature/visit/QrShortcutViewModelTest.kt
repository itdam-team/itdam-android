package com.itdam.app.feature.visit

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeHealthCardSharingStore
import com.itdam.app.data.fake.FakeShareLinkRepository
import com.itdam.app.domain.model.ShareLink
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
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class QrShortcutViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val timeProvider = FixedTimeProvider(Instant.parse("2026-11-20T01:00:00Z"))
    private val sharingStore = FakeHealthCardSharingStore(timeProvider)
    private val fakeRepository = FakeShareLinkRepository(sharingStore, timeProvider)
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
    fun fastPhoneClock_reissuesOnlyAfterValidTime() =
        runTest(dispatcher) {
            // 휴대폰 시계가 한 시간 빨라 받은 링크의 만료 시각이 이미 지난 것으로 보이는 경우
            repository.change = { it.copy(expiresAt = timeProvider.now() - 50.minutes) }
            viewModel.open()

            advanceTimeBy(LINK_TTL - 1.seconds)
            assertEquals(1, repository.issueCount)

            advanceTimeBy(2.seconds)
            assertEquals(2, repository.issueCount)
            viewModel.close()
        }

    @Test
    fun zeroValidTime_reissuesAtMostOncePerMinute() =
        runTest(dispatcher) {
            repository.change = { it.copy(validFor = Duration.ZERO) }
            viewModel.open()

            advanceTimeBy(59.seconds)
            assertEquals(1, repository.issueCount)

            advanceTimeBy(2.seconds)
            assertEquals(2, repository.issueCount)
            viewModel.close()
        }

    @Test
    fun reissueIfExpired_reissuesOnlyWhenValidTimePassedWhileAway() =
        runTest(dispatcher) {
            viewModel.open()
            val first = issuedUrl()

            timeProvider.instant += LINK_TTL - 1.seconds
            viewModel.reissueIfExpired()
            assertEquals(first, issuedUrl())

            // 절전으로 기다리던 시간은 흐르지 않고 휴대폰 시각만 지난 경우
            timeProvider.instant += 1.seconds
            viewModel.reissueIfExpired()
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
    fun openIfNeeded_keepsIssuedQr() =
        runTest(dispatcher) {
            viewModel.openIfNeeded()
            val first = issuedUrl()

            // 살짝 내렸다 다시 펼치거나 화면을 돌린 경우
            viewModel.openIfNeeded()
            viewModel.resume()

            assertEquals(first, issuedUrl())
            assertEquals(1, repository.issueCount)
            viewModel.close()
        }

    @Test
    fun whilePaused_issuesOnlyAfterResume() =
        runTest(dispatcher) {
            viewModel.open()
            viewModel.pause()
            sharingStore.withdraw()

            // 떠나는 화면에서 시트가 마저 펼쳐진 경우
            viewModel.openIfNeeded()
            assertEquals(1, repository.issueCount)

            viewModel.resume()
            assertEquals(ShareLinkIssue.ConsentRequired, viewModel.uiState.value.issue)
            assertEquals(2, repository.issueCount)
            viewModel.close()
        }

    @Test
    fun pauseBeforeFirstIssue_issuesAfterResume() =
        runTest(dispatcher) {
            viewModel.pause()
            viewModel.openIfNeeded()
            assertEquals(0, repository.issueCount)

            viewModel.resume()
            assertEquals(1, repository.issueCount)
            viewModel.close()
        }

    @Test
    fun pause_stopsReissuingButKeepsQr() =
        runTest(dispatcher) {
            viewModel.open()
            val first = issuedUrl()

            viewModel.pause()
            advanceTimeBy(LINK_TTL * 2)
            timeProvider.instant += LINK_TTL * 2
            viewModel.reissueIfExpired()

            assertEquals(first, issuedUrl())
            assertEquals(1, repository.issueCount)
        }

    @Test
    fun withoutConsent_showsGuideInsteadOfQr() =
        runTest(dispatcher) {
            sharingStore.withdraw()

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

    /** 발급 횟수를 세고, 실패나 [change]로 바꾼 링크를 돌려주는 저장소 */
    private class CountingShareLinkRepository(
        private val delegate: ShareLinkRepository,
    ) : ShareLinkRepository {
        var issueCount = 0
        var fails = false
        var change: (ShareLink) -> ShareLink = { it }

        override suspend fun issueShareLink(): ApiResult<ShareLinkIssue> {
            if (fails) return ApiResult.NetworkError(IllegalStateException("연결 실패"))
            issueCount++
            val result = delegate.issueShareLink()
            val issued = (result as? ApiResult.Success)?.data as? ShareLinkIssue.Issued ?: return result
            return ApiResult.Success(ShareLinkIssue.Issued(change(issued.link)))
        }
    }

    private companion object {
        // mock 저장소의 링크 유효 시간 10분
        val LINK_TTL = 10.minutes
    }
}
