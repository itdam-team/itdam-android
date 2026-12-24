package com.itdam.app.data.fake

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.domain.model.ShareLinkIssue
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class FakeShareLinkRepositoryTest {
    private val now = Instant.parse("2026-11-20T01:00:00Z")
    private val timeProvider = FixedTimeProvider(now)
    private val sharingStore = FakeHealthCardSharingStore(timeProvider)
    private val repository = FakeShareLinkRepository(sharingStore, timeProvider)

    @Test
    fun issue_givesExampleUrlExpiringInTenMinutes() =
        runTest {
            val link = assertIs<ShareLinkIssue.Issued>(repository.issueShareLink().getOrNull()).link

            assertTrue(link.url.startsWith("https://itdam.example/r/"))
            assertEquals(TOKEN_LENGTH, link.url.removePrefix("https://itdam.example/r/").length)
            assertEquals(Instant.parse("2026-11-20T01:10:00Z"), link.expiresAt)
            assertEquals(10.minutes, link.validFor)
        }

    @Test
    fun issueAgain_givesNewUrl() =
        runTest {
            val first = assertIs<ShareLinkIssue.Issued>(repository.issueShareLink().getOrNull()).link
            val second = assertIs<ShareLinkIssue.Issued>(repository.issueShareLink().getOrNull()).link

            assertNotEquals(first.url, second.url)
        }

    @Test
    fun withoutConsentOrVisibleItems_givesNoLink() =
        runTest {
            sharingStore.visibleItems = emptySet()
            assertEquals(ApiResult.Success(ShareLinkIssue.NoVisibleItems), repository.issueShareLink())

            sharingStore.withdraw()
            assertEquals(ApiResult.Success(ShareLinkIssue.ConsentRequired), repository.issueShareLink())
        }

    private companion object {
        const val TOKEN_LENGTH = 43
    }
}
