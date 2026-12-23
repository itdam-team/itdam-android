package com.itdam.app.feature.healthcard

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeHealthCardSharingRepository
import com.itdam.app.data.fake.FakeHealthCardSharingStore
import com.itdam.app.domain.model.HealthCardSharingItem
import com.itdam.app.domain.repository.HealthCardSharingRepository
import com.itdam.app.feature.questionnaire.LoadState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class HealthCardSharingViewModelTest {
    private val store = FakeHealthCardSharingStore(FixedTimeProvider(Instant.parse("2026-12-22T01:00:00Z")))
    private val repository = FakeHealthCardSharingRepository(store)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private suspend fun savedItems() = repository.getSharingSettings().getOrNull()?.visibleItems

    @Test
    fun toggle_savesRightAway() =
        runTest {
            val viewModel = HealthCardSharingViewModel(repository)

            viewModel.toggleItem(HealthCardSharingItem.BLOOD_TYPE)
            assertFalse(viewModel.uiState.value.isVisible(HealthCardSharingItem.BLOOD_TYPE))
            assertEquals(HealthCardSharingItem.entries.toSet() - HealthCardSharingItem.BLOOD_TYPE, savedItems())

            viewModel.toggleItem(HealthCardSharingItem.BLOOD_TYPE)
            assertEquals(HealthCardSharingItem.entries.toSet(), savedItems())
        }

    @Test
    fun turningEveryItemOff_showsNoVisibleItemGuide() {
        val viewModel = HealthCardSharingViewModel(repository)
        assertFalse(viewModel.uiState.value.hasNoVisibleItem)

        HealthCardSharingItem.entries.forEach { viewModel.toggleItem(it) }

        assertTrue(viewModel.uiState.value.hasNoVisibleItem)
    }

    @Test
    fun toggleFailure_restoresItemAndNotifies() =
        runTest {
            val failing =
                object : HealthCardSharingRepository by repository {
                    override suspend fun saveVisibleItems(items: Set<HealthCardSharingItem>): ApiResult<Unit> =
                        ApiResult.NetworkError(IllegalStateException())
                }
            val viewModel = HealthCardSharingViewModel(failing)

            viewModel.toggleItem(HealthCardSharingItem.MEDICATIONS)

            assertEquals(HealthCardSharingEvent.SaveFailed, viewModel.events.first())
            assertTrue(viewModel.uiState.value.isVisible(HealthCardSharingItem.MEDICATIONS))
            assertTrue(viewModel.uiState.value.canToggle)
        }

    @Test
    fun whileSaving_ignoresOtherActions() =
        runTest {
            val response = CompletableDeferred<Unit>()
            val savedItems = mutableListOf<Set<HealthCardSharingItem>>()
            // 저장 요청의 응답이 늦는 저장소
            val slow =
                object : HealthCardSharingRepository by repository {
                    override suspend fun saveVisibleItems(items: Set<HealthCardSharingItem>): ApiResult<Unit> {
                        savedItems += items
                        response.await()
                        return repository.saveVisibleItems(items)
                    }
                }
            val viewModel = HealthCardSharingViewModel(slow)
            viewModel.toggleItem(HealthCardSharingItem.MEDICATIONS)
            val saving = viewModel.uiState.value
            assertTrue(saving.isSaving)

            viewModel.toggleItem(HealthCardSharingItem.DISEASES)
            viewModel.requestWithdraw()
            assertEquals(saving, viewModel.uiState.value)

            response.complete(Unit)
            assertEquals(1, savedItems.size)
            assertFalse(viewModel.uiState.value.isSaving)
        }

    @Test
    fun withdraw_asksFirstAndDisablesToggles() =
        runTest {
            val viewModel = HealthCardSharingViewModel(repository)

            viewModel.requestWithdraw()
            assertTrue(viewModel.uiState.value.isWithdrawDialogOpen)
            viewModel.dismissWithdrawDialog()
            assertTrue(viewModel.uiState.value.isConsented)

            viewModel.requestWithdraw()
            viewModel.withdraw()
            assertFalse(viewModel.uiState.value.isWithdrawDialogOpen)
            assertFalse(viewModel.uiState.value.isConsented)
            assertNull(store.consentedOn)

            viewModel.toggleItem(HealthCardSharingItem.MEDICATIONS)
            assertEquals(HealthCardSharingItem.entries.toSet(), savedItems())
        }

    @Test
    fun agree_savesConsentAndLeaves() =
        runTest {
            store.withdraw()
            val viewModel = HealthCardSharingViewModel(repository)
            assertFalse(viewModel.uiState.value.canToggle)

            viewModel.agree()

            assertEquals(HealthCardSharingEvent.Agreed, viewModel.events.first())
            assertEquals(
                2026,
                store.consentedOn
                    ?.year,
            )
        }

    @Test
    fun loadFailure_showsRetryAndRecovers() {
        var fails = true
        val flaky =
            object : HealthCardSharingRepository by repository {
                override suspend fun getSharingSettings() =
                    if (fails) ApiResult.NetworkError(IllegalStateException()) else repository.getSharingSettings()
            }
        val viewModel = HealthCardSharingViewModel(flaky)
        assertEquals(LoadState.LoadFailed, viewModel.uiState.value.loadState)

        fails = false
        viewModel.load()
        assertEquals(LoadState.Loaded, viewModel.uiState.value.loadState)
    }
}
