package com.itdam.app.data.fake

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.domain.model.HealthCardSharingItem
import com.itdam.app.domain.model.ShareLinkIssue
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class FakeHealthCardSharingRepositoryTest {
    private val timeProvider = FixedTimeProvider(Instant.parse("2026-12-22T01:00:00Z"))
    private val store = FakeHealthCardSharingStore(timeProvider)
    private val repository = FakeHealthCardSharingRepository(store)
    private val shareLinkRepository = FakeShareLinkRepository(store, timeProvider)

    @Test
    fun settings_startConsentedWithEveryItemVisible() =
        runTest {
            val settings = repository.getSharingSettings().getOrNull()

            assertEquals(LocalDate(2026, 12, 22), settings?.consentedOn)
            assertEquals(HealthCardSharingItem.entries.toSet(), settings?.visibleItems)
            assertEquals(10.minutes, settings?.linkValidFor)
            assertEquals(30.minutes, settings?.viewableFor)
        }

    @Test
    fun savedItems_decideWhetherLinkIsIssued() =
        runTest {
            repository.saveVisibleItems(emptySet())
            assertEquals(ApiResult.Success(ShareLinkIssue.NoVisibleItems), shareLinkRepository.issueShareLink())

            repository.saveVisibleItems(setOf(HealthCardSharingItem.MEDICATIONS))
            assertEquals(setOf(HealthCardSharingItem.MEDICATIONS), repository.getSharingSettings().getOrNull()?.visibleItems)
            assertIs<ShareLinkIssue.Issued>(shareLinkRepository.issueShareLink().getOrNull())
        }

    @Test
    fun withdrawingAndAgreeing_changesConsentAndLink() =
        runTest {
            repository.withdrawDoctorViewConsent()
            assertNull(repository.getSharingSettings().getOrNull()?.consentedOn)
            assertEquals(ApiResult.Success(ShareLinkIssue.ConsentRequired), shareLinkRepository.issueShareLink())

            timeProvider.instant += 1.days
            repository.agreeToDoctorView("mock")
            assertEquals(LocalDate(2026, 12, 23), repository.getSharingSettings().getOrNull()?.consentedOn)
            assertIs<ShareLinkIssue.Issued>(shareLinkRepository.issueShareLink().getOrNull())
        }
}
