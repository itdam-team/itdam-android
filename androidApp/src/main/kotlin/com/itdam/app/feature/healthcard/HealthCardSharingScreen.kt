package com.itdam.app.feature.healthcard

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.component.BorderWidth
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamBottomButton
import com.itdam.app.designsystem.component.ItdamDialog
import com.itdam.app.designsystem.component.ItdamDialogButtons
import com.itdam.app.designsystem.component.ItdamInfoTag
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamLoadingPlaceholder
import com.itdam.app.designsystem.component.ItdamToastHost
import com.itdam.app.designsystem.component.ItdamToggle
import com.itdam.app.designsystem.component.ItdamTopBar
import com.itdam.app.designsystem.component.showSaveFailedToast
import com.itdam.app.designsystem.theme.ItdamPalette
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.HealthCardSharingItem
import com.itdam.app.domain.model.HealthCardSharingSettings
import com.itdam.app.feature.questionnaire.LoadState
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Duration.Companion.minutes

/**
 * 05-03 건강 카드 공개 설정, 의료진 열람 동의와 QR로 보여 줄 항목을 정함 (High fi 공개 설정)
 * 05-01 건강 카드와 03-06 QR 시트, 06-01 더보기에서 들어오고 [동의하고 계속]을 저장하면 들어온 화면으로 돌아감
 * 토글은 누르는 대로 저장하고, 동의 전에는 누를 수 없음, 저장 중에는 [뒤로]와 시스템 뒤로 가기에 반응하지 않음
 */
@Composable
internal fun HealthCardSharingScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HealthCardSharingViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val toastHostState = remember { SnackbarHostState() }
    val requestBack: () -> Unit = { if (!viewModel.requestLeave()) onBack() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                HealthCardSharingEvent.Agreed -> onBack()

                // 토스트가 사라지기를 기다리면 다시 눌러 저장에 성공했을 때 이동이 늦어져 따로 띄움
                HealthCardSharingEvent.SaveFailed -> launch { toastHostState.showSaveFailedToast() }
            }
        }
    }

    BackHandler(onBack = requestBack)

    HealthCardSharingScreen(
        uiState = uiState,
        onBack = requestBack,
        onRetry = viewModel::load,
        onToggleItem = viewModel::toggleItem,
        onAgree = viewModel::agree,
        onWithdraw = viewModel::requestWithdraw,
        toastHostState = toastHostState,
        modifier = modifier,
    )

    if (uiState.isWithdrawDialogOpen) {
        ItdamDialog(onDismiss = viewModel::dismissWithdrawDialog, title = WITHDRAW_TITLE, message = WITHDRAW_MESSAGE) {
            ItdamDialogButtons(
                dismissText = CANCEL,
                onDismiss = viewModel::dismissWithdrawDialog,
                confirmText = WITHDRAW_CONFIRM,
                onConfirm = viewModel::withdraw,
            )
        }
    }
}

@Composable
private fun HealthCardSharingScreen(
    uiState: HealthCardSharingUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onToggleItem: (HealthCardSharingItem) -> Unit,
    onAgree: () -> Unit,
    onWithdraw: () -> Unit,
    toastHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = ItdamTheme.colors.bgSurface,
        topBar = { ItdamTopBar(title = TITLE, onBack = onBack) },
        bottomBar = {
            if (uiState.loadState == LoadState.Loaded && !uiState.isConsented) {
                ItdamBottomButton(text = AGREE, onClick = onAgree, enabled = !uiState.isSaving)
            }
        },
        snackbarHost = { ItdamToastHost(hostState = toastHostState) },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding).fillMaxSize()
        val settings = uiState.settings
        when {
            uiState.loadState == LoadState.LoadFailed -> {
                ItdamLoadError(onRetry = onRetry, modifier = contentModifier)
            }

            uiState.loadState == LoadState.Loading || settings == null -> {
                ItdamLoadingPlaceholder(modifier = contentModifier)
            }

            else -> {
                SharingContent(
                    uiState = uiState,
                    settings = settings,
                    onToggleItem = onToggleItem,
                    onWithdraw = onWithdraw,
                    modifier = contentModifier,
                )
            }
        }
    }
}

@Composable
private fun SharingContent(
    uiState: HealthCardSharingUiState,
    settings: HealthCardSharingSettings,
    onToggleItem: (HealthCardSharingItem) -> Unit,
    onWithdraw: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ItdamTheme.spacing
    Column(
        modifier =
            modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.xl, vertical = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        ConsentCard(settings = settings, onWithdraw = onWithdraw)
        Text(
            text = ITEMS_TITLE,
            style = ItdamTheme.typography.semiBold20,
            color = ItdamTheme.colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        SettingCard {
            HealthCardSharingItem.entries.forEachIndexed { index, item ->
                if (index > 0) SettingDivider()
                SharingItemRow(
                    item = item,
                    isVisible = uiState.isVisible(item),
                    enabled = uiState.isConsented,
                    onToggle = { onToggleItem(item) },
                )
            }
        }
        if (uiState.hasNoVisibleItem) {
            Text(text = NO_VISIBLE_ITEM, style = ItdamTheme.typography.medium14, color = ItdamTheme.colors.textSecondary)
        }
        // High fi에 그림이 없어 항목 토글과 같은 카드 모양으로 둠
        SettingCard {
            SharingTimeRow(label = LINK_VALID_TIME, minutes = settings.linkValidFor.inWholeMinutes)
            SettingDivider()
            SharingTimeRow(label = VIEWABLE_TIME, minutes = settings.viewableFor.inWholeMinutes)
        }
        Text(text = MEMO_NOTICE, style = ItdamTheme.typography.regular14, color = ItdamTheme.colors.textSecondary)
    }
}

/** 의료진 열람 동의 카드, 동의했으면 동의한 날과 [동의 철회], 동의 전이면 무엇이 얼마 동안 보이는지 안내 */
@Composable
private fun ConsentCard(
    settings: HealthCardSharingSettings,
    onWithdraw: () -> Unit,
) {
    val consentedOn = settings.consentedOn
    SettingCard {
        Column(
            modifier = Modifier.padding(vertical = ItdamTheme.spacing.lg),
            // High fi 10을 md로 맞춤
            verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
        ) {
            Text(text = CONSENT_TITLE, style = ItdamTheme.typography.medium16, color = ItdamTheme.colors.textPrimary)
            if (consentedOn == null) {
                Text(
                    text = consentGuide(settings),
                    style = ItdamTheme.typography.regular14,
                    color = ItdamTheme.colors.textSecondary,
                )
            } else {
                ItdamInfoTag(text = "$CONSENTED · ${consentedOn.yearMonthDayText()}")
                Text(
                    text = WITHDRAW,
                    style = ItdamTheme.typography.medium12,
                    color = ItdamTheme.colors.textSecondary,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable(role = Role.Button, onClick = onWithdraw).padding(ItdamTheme.spacing.xs),
                )
            }
        }
    }
}

/** 공개 항목 한 줄, 줄 전체를 누르면 켜고 끔 */
@Composable
private fun SharingItemRow(
    item: HealthCardSharingItem,
    isVisible: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .toggleable(value = isVisible, enabled = enabled, role = Role.Switch, onValueChange = { onToggle() })
                .padding(vertical = ItdamTheme.spacing.lg),
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = item.label,
            style = ItdamTheme.typography.medium16,
            color = if (enabled) ItdamTheme.colors.textPrimary else ItdamTheme.colors.textDisabled,
            modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
        )
        ItdamToggle(checked = isVisible, onCheckedChange = null, enabled = enabled)
    }
}

/** 바꿀 수 없는 시간 한 줄, 예: "QR 유효 시간 10분" */
@Composable
private fun SharingTimeRow(
    label: String,
    minutes: Long,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = ItdamTheme.spacing.lg).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
    ) {
        Text(
            text = label,
            style = ItdamTheme.typography.medium16,
            color = ItdamTheme.colors.textPrimary,
            modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
        )
        Text(text = minutesText(minutes), style = ItdamTheme.typography.medium16, color = ItdamTheme.colors.textSecondary)
    }
}

/** 테두리 카드, High fi 모서리 15 · 안쪽 여백 15를 md · lg로 맞추고 위아래 여백은 줄마다 둠 */
@Composable
private fun SettingCard(content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(ItdamTheme.radius.md)
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(ItdamTheme.colors.bgSurface, shape)
                .border(BorderWidth, ItdamTheme.colors.borderDefault, shape)
                .padding(horizontal = ItdamTheme.spacing.lg),
        content = content,
    )
}

@Composable
private fun SettingDivider() {
    HorizontalDivider(thickness = BorderWidth, color = DividerColor)
}

private fun minutesText(minutes: Long): String = "${minutes}분"

// 임시 - 열람 동의 안내 문구 확정되면 교체
private fun consentGuide(settings: HealthCardSharingSettings): String =
    "QR을 찍은 의료진이 켜 둔 항목을 볼 수 있어요. " +
        "QR은 ${minutesText(settings.linkValidFor.inWholeMinutes)} 안에 찍어야 하고, " +
        "연 페이지는 ${minutesText(settings.viewableFor.inWholeMinutes)} 동안 열려요."

private const val TITLE = "공개 설정"
private const val CONSENT_TITLE = "의료진 열람 동의"
private const val CONSENTED = "동의함"
private const val WITHDRAW = "동의 철회"
private const val AGREE = "동의하고 계속"
private const val ITEMS_TITLE = "QR로 보여줄 항목"
private const val NO_VISIBLE_ITEM = "보여줄 항목이 없어요"
private const val LINK_VALID_TIME = "QR 유효 시간"
private const val VIEWABLE_TIME = "열람 시간"
private const val MEMO_NOTICE = "질문과 메모는 QR로 보이지 않아요."
private const val CANCEL = "취소"
private const val WITHDRAW_CONFIRM = "철회"

// 임시 - 철회 확인 팝업 문구 확정되면 교체
private const val WITHDRAW_TITLE = "의료진 열람 동의를 철회할까요?"
private const val WITHDRAW_MESSAGE = "보여 준 QR과 열려 있는 페이지가 바로 닫혀요."

// High fi 구분선 #EEEEEE, 맞는 색 역할이 없어 원색을 씀
private val DividerColor = ItdamPalette.gray200

private const val LARGE_FONT_SCALE = 2f

private val PreviewSettings =
    HealthCardSharingSettings(
        consentedOn = LocalDate(2026, 12, 2),
        visibleItems = HealthCardSharingItem.entries.toSet() - HealthCardSharingItem.MEDICAL_HISTORY,
        linkValidFor = 10.minutes,
        viewableFor = 30.minutes,
    )

@Composable
private fun HealthCardSharingPreviewContent(settings: HealthCardSharingSettings) {
    ItdamTheme {
        HealthCardSharingScreen(
            uiState = HealthCardSharingUiState(loadState = LoadState.Loaded, settings = settings),
            onBack = {},
            onRetry = {},
            onToggleItem = {},
            onAgree = {},
            onWithdraw = {},
            toastHostState = SnackbarHostState(),
        )
    }
}

@Preview
@Composable
private fun HealthCardSharingScreenPreview() {
    HealthCardSharingPreviewContent(PreviewSettings)
}

@Preview
@Composable
private fun HealthCardSharingScreenBeforeConsentPreview() {
    HealthCardSharingPreviewContent(PreviewSettings.copy(consentedOn = null))
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun HealthCardSharingScreenLargeFontPreview() {
    HealthCardSharingPreviewContent(PreviewSettings.copy(visibleItems = emptySet()))
}
