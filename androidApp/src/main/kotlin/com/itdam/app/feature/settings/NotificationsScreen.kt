package com.itdam.app.feature.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.itdam.app.R
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamTabChip
import com.itdam.app.designsystem.component.ItdamTopBar
import com.itdam.app.designsystem.component.contentPressClickable
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.NotificationKind
import com.itdam.app.domain.model.ReceivedNotification
import com.itdam.app.domain.rule.ElapsedTime
import com.itdam.app.domain.rule.elapsedTimeOf
import com.itdam.app.feature.home.homeShadow
import com.itdam.app.feature.home.monthDayText
import com.itdam.app.feature.questionnaire.LoadState
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDate
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * 06-04 알림, 받은 알림을 최근 순으로 보여 주고 전체 · 복약 · 진료 탭으로 걸러 봄 (High fi 알림)
 * 알림을 누르면 [onOpenHome]으로 그 날짜의 홈을 열고, 진료 알림의 [수신 거부 : 환경설정]은 06-03으로 이동
 * 화면을 열어 둔 동안 지난 시간을 1분마다 다시 맞춤
 */
@Composable
internal fun NotificationsScreen(
    onOpenHome: (date: LocalDate) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NotificationsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.load()
            while (true) {
                delay(NowUpdateInterval)
                viewModel.updateNow()
            }
        }
    }

    NotificationsScreen(
        uiState = uiState,
        actions =
            NotificationsActions(
                onBack = onBack,
                onRetry = viewModel::load,
                onLoadMore = viewModel::loadMore,
                onRetryEnd = viewModel::retryEnd,
                onTabSelect = viewModel::selectTab,
                onOpen = { notification -> onOpenHome(viewModel.homeDateOf(notification)) },
                onOpenNotificationSettings = onOpenNotificationSettings,
            ),
        modifier = modifier,
    )
}

/** 06-04 화면에서 사용자가 누르는 일 묶음 */
private class NotificationsActions(
    val onBack: () -> Unit,
    val onRetry: () -> Unit,
    val onLoadMore: () -> Unit,
    val onRetryEnd: () -> Unit,
    val onTabSelect: (NotificationTab) -> Unit,
    val onOpen: (ReceivedNotification) -> Unit,
    val onOpenNotificationSettings: () -> Unit,
)

@Composable
private fun NotificationsScreen(
    uiState: NotificationsUiState,
    actions: NotificationsActions,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = ItdamTheme.colors.bgCanvas,
        topBar = { ItdamTopBar(title = TITLE, onBack = actions.onBack) },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding).fillMaxSize()
        when (uiState.loadState) {
            LoadState.LoadFailed -> ItdamLoadError(onRetry = actions.onRetry, modifier = contentModifier)
            LoadState.Loading -> NotificationsSkeleton(modifier = contentModifier)
            LoadState.Loaded -> NotificationList(uiState = uiState, actions = actions, modifier = contentModifier)
        }
    }
}

@Composable
private fun NotificationList(
    uiState: NotificationsUiState,
    actions: NotificationsActions,
    modifier: Modifier = Modifier,
) {
    val spacing = ItdamTheme.spacing
    val notifications = uiState.visibleNotifications
    val listState = rememberLazyListState()
    val isNearEnd by remember(listState) {
        derivedStateOf {
            val layout = listState.layoutInfo
            (layout.visibleItemsInfo.lastOrNull()?.index ?: 0) >= layout.totalItemsCount - LOAD_MORE_DISTANCE
        }
    }
    // 불러온 묶음에 보일 알림이 없어도 이어서 조회하도록 넘길 값이 바뀔 때도 확인, 실패하면 다시 시도를 누를 때까지 기다림
    val nextCursor = uiState.list?.nextCursor
    LaunchedEffect(uiState.selectedTab, isNearEnd, nextCursor, uiState.listEnd) {
        if (isNearEnd && nextCursor != null && uiState.listEnd == NotificationListEnd.LOADING) actions.onLoadMore()
    }
    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(start = spacing.xl, top = spacing.lg, end = spacing.xl, bottom = spacing.xl),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                NotificationTab.entries.forEach { tab ->
                    ItdamTabChip(
                        text = AnnotatedString(tab.label),
                        selected = tab == uiState.selectedTab,
                        onClick = { actions.onTabSelect(tab) },
                    )
                }
            }
        }
        items(notifications, key = { it.id }) { notification ->
            NotificationCard(
                notification = notification,
                elapsedText = elapsedTimeOf(sentAt = notification.sentAt, now = uiState.now).text(),
                onClick = { actions.onOpen(notification) },
                onOpenNotificationSettings = actions.onOpenNotificationSettings,
            )
        }
        when (uiState.listEnd) {
            NotificationListEnd.NONE -> {}

            NotificationListEnd.EMPTY -> {
                item { EmptyText() }
            }

            NotificationListEnd.LOADING -> {
                item { MoreNotificationsSkeleton() }
            }

            NotificationListEnd.FAILED -> {
                item { ItdamLoadError(onRetry = actions.onRetryEnd, modifier = Modifier.fillMaxWidth()) }
            }
        }
    }
}

@Composable
private fun EmptyText() {
    Text(
        text = EMPTY_TEXT,
        style = ItdamTheme.typography.regular16,
        color = ItdamTheme.colors.textSecondary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = ItdamTheme.spacing.xl),
    )
}

/** 알림 하나, 종류 아이콘 옆에 제목 · 지난 시간 · 본문, 진료 알림에만 06-03으로 가는 글자 버튼 */
@Composable
private fun NotificationCard(
    notification: ReceivedNotification,
    elapsedText: String,
    onClick: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
) {
    val spacing = ItdamTheme.spacing
    val typography = ItdamTheme.typography
    val colors = ItdamTheme.colors
    // High fi 안쪽 여백 18을 xl로 맞춤, 그림자는 홈 카드와 같은 값
    val shape = RoundedCornerShape(ItdamTheme.radius.lg)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .homeShadow(shape)
                .clip(shape)
                .background(colors.bgSurface, shape)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(spacing.xl),
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Image(painter = painterResource(notification.kind.iconRes), contentDescription = null, modifier = Modifier.size(KindIconSize))
        // High fi 제목과 본문 사이 6을 sm으로 맞춤
        Column(modifier = Modifier.weight(FILL_REMAINING_WEIGHT), verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                Text(
                    text = notification.title,
                    style = typography.medium14,
                    color = colors.textTertiary,
                    modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
                )
                Text(text = elapsedText, style = typography.medium12, color = colors.textDisabled)
            }
            Text(text = notification.body, style = typography.regular16, color = colors.textPrimary)
            if (notification.kind == NotificationKind.VISIT) {
                Text(
                    text = OPT_OUT,
                    style = typography.medium12,
                    color = colors.textSecondary,
                    modifier =
                        Modifier.contentPressClickable(
                            onClick = onOpenNotificationSettings,
                            touchPadding = PaddingValues(vertical = spacing.xs),
                        ),
                )
            }
        }
    }
}

@get:DrawableRes
private val NotificationKind.iconRes: Int
    get() =
        when (this) {
            NotificationKind.MEDICATION -> R.drawable.ic_pill_menu
            NotificationKind.VISIT -> R.drawable.ic_calendar_menu
        }

private fun ElapsedTime.text(): String =
    when (this) {
        ElapsedTime.JustNow -> JUST_NOW
        is ElapsedTime.Minutes -> "${count}분 전"
        is ElapsedTime.Hours -> "${count}시간 전"
        is ElapsedTime.Days -> "${count}일 전"
        is ElapsedTime.OnDate -> date.monthDayText()
    }

private const val TITLE = "알림"
private const val OPT_OUT = "[수신 거부 : 환경설정]"
private const val JUST_NOW = "방금 전"

// 임시 - 받은 알림이 없을 때의 문구 확정되면 교체
private const val EMPTY_TEXT = "받은 알림이 없어요"

/** 끝에서 이만큼 남았을 때 이어서 조회 */
private const val LOAD_MORE_DISTANCE = 5

internal val KindIconSize = 20.dp
private val NowUpdateInterval = 1.minutes

private const val LARGE_FONT_SCALE = 2f
private val PreviewNow = Instant.parse("2026-11-20T04:00:00Z")
private val PreviewNotifications =
    listOf(
        ReceivedNotification(
            id = "1",
            kind = NotificationKind.MEDICATION,
            title = "점심 약 드실 시간이에요",
            body = "식후 30분 감기약 챙겨 드세요.",
            targetDate = null,
            sentAt = PreviewNow - 30.minutes,
        ),
        ReceivedNotification(
            id = "2",
            kind = NotificationKind.VISIT,
            title = "오늘은 예시내과 진료일입니다.",
            body = "홈에서 [진료 시작]을 누르고 건강 카드를 의사 선생님께 보여주세요.",
            targetDate = null,
            sentAt = PreviewNow - 5.hours,
        ),
    )
private val PreviewUiState =
    NotificationsUiState(
        now = PreviewNow,
        lists =
            mapOf(NotificationTab.ALL to NotificationList(PreviewNotifications, nextCursor = null)),
    )

@Composable
private fun NotificationsPreviewContent() {
    ItdamTheme { NotificationsScreen(uiState = PreviewUiState, actions = NotificationsActions({}, {}, {}, {}, {}, {}, {})) }
}

@Preview
@Composable
private fun NotificationsScreenPreview() {
    NotificationsPreviewContent()
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun NotificationsScreenLargeFontPreview() {
    NotificationsPreviewContent()
}
