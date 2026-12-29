package com.itdam.app.feature.settings

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeNotificationRepository
import com.itdam.app.domain.repository.NotificationRepository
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
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationSettingsViewModelTest {
    private val repository = FakeNotificationRepository(FixedTimeProvider(Instant.parse("2026-11-20T01:00:00Z")))

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun toggle_savesOnlyThatNotification() =
        runTest {
            val viewModel = NotificationSettingsViewModel(repository)

            viewModel.toggleMedication()

            val saved = repository.getNotificationSettings().getOrNull()!!
            assertFalse(saved.isMedicationEnabled)
            assertTrue(saved.isVisitEnabled)
            assertEquals(saved, viewModel.uiState.value.settings)
        }

    @Test
    fun saveFailure_revertsEveryToggleAndStays() =
        runTest(UnconfinedTestDispatcher()) {
            val response = CompletableDeferred<Unit>()
            var saveCount = 0
            val slow =
                object : NotificationRepository by repository {
                    override suspend fun saveNotificationSettings(
                        isMedicationEnabled: Boolean,
                        isVisitEnabled: Boolean,
                    ): ApiResult<Unit> {
                        saveCount++
                        response.await()
                        return ApiResult.NetworkError(IllegalStateException())
                    }
                }
            val viewModel = NotificationSettingsViewModel(slow)
            val before = viewModel.uiState.value.settings

            viewModel.toggleVisit()
            assertFalse(
                viewModel.uiState.value.settings!!
                    .isVisitEnabled,
            )
            viewModel.toggleMedication()
            assertFalse(
                viewModel.uiState.value.settings!!
                    .isMedicationEnabled,
            )
            assertEquals(1, saveCount)
            assertTrue(viewModel.requestLeave())

            response.complete(Unit)
            assertEquals(NotificationSettingsEvent.SaveFailed, viewModel.events.first())
            assertEquals(before, viewModel.uiState.value.settings)
            assertFalse(viewModel.requestLeave())
        }
}
