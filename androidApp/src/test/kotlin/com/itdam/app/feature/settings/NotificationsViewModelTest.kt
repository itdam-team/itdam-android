package com.itdam.app.feature.settings

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeNotificationRepository
import com.itdam.app.domain.model.NotificationKind
import com.itdam.app.domain.model.ReceivedNotificationPage
import com.itdam.app.domain.repository.NotificationRepository
import com.itdam.app.feature.questionnaire.LoadState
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
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationsViewModelTest {
    // 앱 기준 시간대로 2026-11-20 13:00
    private val timeProvider = FixedTimeProvider(Instant.parse("2026-11-20T04:00:00Z"))
    private val repository = FakeNotificationRepository(timeProvider)
    private val today = LocalDate(year = 2026, month = 11, day = 20)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(notificationRepository: NotificationRepository = repository) =
        NotificationsViewModel(notificationRepository = notificationRepository, timeProvider = timeProvider)

    @Test
    fun tabs_showOnlyTheirKind() {
        val viewModel = viewModel()
        viewModel.load()
        val all = viewModel.uiState.value.visibleNotifications

        viewModel.selectTab(NotificationTab.MEDICATION)
        assertEquals(all.filter { it.kind == NotificationKind.MEDICATION }, viewModel.uiState.value.visibleNotifications)

        viewModel.selectTab(NotificationTab.VISIT)
        assertEquals(all.filter { it.kind == NotificationKind.VISIT }, viewModel.uiState.value.visibleNotifications)
        assertTrue(
            viewModel.uiState.value.visibleNotifications
                .isNotEmpty(),
        )
    }

    @Test
    fun homeDate_isTargetDateForMedicationAndTodayForVisit() {
        val viewModel = viewModel()
        viewModel.load()
        val notifications = viewModel.uiState.value.visibleNotifications
        val oldMedication = notifications.last { it.kind == NotificationKind.MEDICATION }
        val oldVisit = notifications.last { it.kind == NotificationKind.VISIT }

        assertEquals(LocalDate(year = 2026, month = 11, day = 19), viewModel.homeDateOf(oldMedication))
        assertEquals(today, viewModel.homeDateOf(oldVisit))
    }

    @Test
    fun loadFailure_keepsShownNotifications() {
        var isFailing = true
        val flaky =
            object : NotificationRepository by repository {
                override suspend fun getReceivedNotifications(
                    kind: NotificationKind?,
                    cursor: String?,
                ): ApiResult<ReceivedNotificationPage> =
                    if (isFailing) ApiResult.NetworkError(IllegalStateException()) else repository.getReceivedNotifications(kind, cursor)
            }
        val viewModel = viewModel(flaky)
        viewModel.load()
        assertEquals(LoadState.LoadFailed, viewModel.uiState.value.loadState)

        isFailing = false
        viewModel.load()
        val shown = viewModel.uiState.value.visibleNotifications
        assertTrue(shown.isNotEmpty())

        isFailing = true
        viewModel.load()
        assertEquals(LoadState.Loaded, viewModel.uiState.value.loadState)
        assertEquals(shown, viewModel.uiState.value.visibleNotifications)
    }

    @Test
    fun lateResultOfPreviousLoad_isIgnored() =
        runTest {
            val oldResult = repository.getReceivedNotifications(kind = null, cursor = null)
            val lateAnswer = CompletableDeferred<ApiResult<ReceivedNotificationPage>>()
            var answer: suspend () -> ApiResult<ReceivedNotificationPage> = { lateAnswer.await() }
            val slow =
                object : NotificationRepository by repository {
                    override suspend fun getReceivedNotifications(
                        kind: NotificationKind?,
                        cursor: String?,
                    ): ApiResult<ReceivedNotificationPage> = answer()
                }
            val viewModel = viewModel(slow)
            viewModel.load()

            answer = { ApiResult.Success(ReceivedNotificationPage(emptyList(), nextCursor = null)) }
            viewModel.load()
            lateAnswer.complete(oldResult)

            assertEquals(emptyList(), viewModel.uiState.value.visibleNotifications)
        }

    @Test
    fun updateNow_followsClock() {
        val viewModel = viewModel()
        timeProvider.instant += 5.minutes

        viewModel.updateNow()

        assertEquals(timeProvider.now(), viewModel.uiState.value.now)
    }
}
