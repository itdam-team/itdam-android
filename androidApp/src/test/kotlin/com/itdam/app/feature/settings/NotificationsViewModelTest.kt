package com.itdam.app.feature.settings

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.FixedTimeProvider
import com.itdam.app.data.fake.FakeNotificationRepository
import com.itdam.app.domain.model.NotificationKind
import com.itdam.app.domain.model.ReceivedNotification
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

    @Test
    fun loadMore_appendsUntilLastPage() {
        val paged = PagedRepository(total = 5)
        val viewModel = viewModel(paged)
        viewModel.load()
        assertEquals(listOf("5", "4"), viewModel.shownIds())
        assertEquals(NotificationListEnd.LOADING, viewModel.uiState.value.listEnd)

        viewModel.loadMore()
        viewModel.loadMore()
        assertEquals(listOf("5", "4", "3", "2", "1"), viewModel.shownIds())
        assertEquals(NotificationListEnd.NONE, viewModel.uiState.value.listEnd)

        val callCount = paged.cursors.size
        viewModel.loadMore()
        assertEquals(callCount, paged.cursors.size)
    }

    @Test
    fun loadMoreFailure_waitsForRetry() {
        val paged = PagedRepository(total = 3)
        val viewModel = viewModel(paged)
        viewModel.load()

        paged.isFailing = true
        viewModel.loadMore()
        assertEquals(listOf("3", "2"), viewModel.shownIds())
        assertEquals(NotificationListEnd.FAILED, viewModel.uiState.value.listEnd)

        paged.isFailing = false
        viewModel.retryEnd()
        assertEquals(listOf("3", "2", "1"), viewModel.shownIds())
    }

    @Test
    fun reload_keepsLoadedPagesWhenConnected() {
        val paged = PagedRepository(total = 5)
        val viewModel = viewModel(paged)
        viewModel.load()
        viewModel.loadMore()

        paged.total = 6
        viewModel.load()
        assertEquals(listOf("6", "5", "4", "3", "2"), viewModel.shownIds())

        // 새 묶음이 보던 목록과 이어지지 않으면 사이가 빠지므로 처음부터 다시 쌓음
        paged.total = 10
        viewModel.load()
        assertEquals(listOf("10", "9"), viewModel.shownIds())
        viewModel.loadMore()
        assertEquals(listOf("10", "9", "8", "7"), viewModel.shownIds())
    }

    @Test
    fun emptyList_isKnownOnlyAfterLastPage() {
        var page = ReceivedNotificationPage(emptyList(), nextCursor = "1")
        val hidden =
            object : NotificationRepository by repository {
                override suspend fun getReceivedNotifications(
                    kind: NotificationKind?,
                    cursor: String?,
                ): ApiResult<ReceivedNotificationPage> = ApiResult.Success(page)
            }
        val viewModel = viewModel(hidden)
        viewModel.load()
        assertEquals(NotificationListEnd.LOADING, viewModel.uiState.value.listEnd)

        page = ReceivedNotificationPage(emptyList(), nextCursor = null)
        viewModel.loadMore()
        assertEquals(NotificationListEnd.EMPTY, viewModel.uiState.value.listEnd)
    }

    private fun NotificationsViewModel.shownIds(): List<String> = uiState.value.visibleNotifications.map { it.id }

    /** 번호가 큰 것부터 두 개씩 돌려주는 받은 알림, 넘길 값은 그 묶음의 마지막 번호 */
    private inner class PagedRepository(
        var total: Int,
    ) : NotificationRepository by repository {
        var isFailing = false
        val cursors = mutableListOf<String?>()

        override suspend fun getReceivedNotifications(
            kind: NotificationKind?,
            cursor: String?,
        ): ApiResult<ReceivedNotificationPage> {
            cursors += cursor
            if (isFailing) return ApiResult.NetworkError(IllegalStateException())
            val first = cursor?.let { it.toInt() - 1 } ?: total
            val ids = (first downTo maxOf(first - 1, 1)).toList()
            val notifications =
                ids.map { id ->
                    ReceivedNotification(
                        id = id.toString(),
                        kind = NotificationKind.VISIT,
                        title = "예시 제목",
                        body = "예시 내용",
                        targetDate = null,
                        sentAt = timeProvider.now(),
                    )
                }
            return ApiResult.Success(ReceivedNotificationPage(notifications, nextCursor = ids.last().takeIf { it > 1 }?.toString()))
        }
    }
}
