package com.itdam.app.feature.healthcard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamLoadingPlaceholder
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.component.ScrimColor
import com.itdam.app.designsystem.theme.ItdamPalette
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.HealthCardSharingItem
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.feature.questionnaire.LoadState
import com.itdam.app.feature.visit.QrShortcutUiState
import com.itdam.app.feature.visit.QrShortcutViewModel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * 02-01 홈 위에 펼쳐지는 05-01 건강 카드 시트 (High fi 건강 카드)
 * [건강카드 닫기] · 아래로 밀기 · 어두운 바깥 · 휴대폰의 뒤로 가기로 닫고, 완전히 접힌 뒤 [onCollapsed] 호출
 * [현재 진료중이신가요?]는 [onAskInVisit]으로 03-03 팝업을 열고, 오늘 진료를 조회하는 동안([isAskingVisit])은 꺼짐
 * 내용만큼 올라오고 화면의 [MAX_HEIGHT_FRACTION]을 넘으면 시트 안에서 스크롤
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HealthCardSheet(
    viewModel: HealthCardViewModel,
    qrViewModel: QrShortcutViewModel,
    onCollapsed: () -> Unit,
    onEdit: () -> Unit,
    onOpenSharingSettings: () -> Unit,
    onContinueQuestionnaire: (QuestionnaireItem) -> Unit,
    onAskInVisit: () -> Unit,
    isAskingVisit: Boolean,
) {
    val uiState by viewModel.uiState.collectAsState()
    val qrUiState by qrViewModel.uiState.collectAsState()
    var isQrEnlarged by rememberSaveable { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val closeSheet: () -> Unit = {
        scope.launch { sheetState.hide() }.invokeOnCompletion { if (!sheetState.isVisible) onCollapsed() }
    }
    // 화면을 껐다 켜거나 다른 앱에서 돌아왔을 때 만료된 QR이 남지 않게 함
    LifecycleResumeEffect(qrViewModel) {
        qrViewModel.reissueIfExpired()
        onPauseOrDispose {}
    }
    ModalBottomSheet(
        onDismissRequest = onCollapsed,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = ItdamTheme.radius.xxl, topEnd = ItdamTheme.radius.xxl),
        containerColor = Color.Transparent,
        scrimColor = ScrimColor,
        dragHandle = null,
        // 그라데이션 바탕이 내비게이션 막대 뒤까지 깔리도록 아래 여백은 안쪽에서 둠
        contentWindowInsets = { WindowInsets(0) },
    ) {
        HealthCardSheetBody(
            uiState = uiState,
            qrUiState = qrUiState,
            isAskingVisit = isAskingVisit,
            actions =
                HealthCardActions(
                    onClose = closeSheet,
                    onRetry = viewModel::load,
                    onEdit = onEdit,
                    onToggleExpanded = viewModel::toggleExpanded,
                    onEnlargeQr = { isQrEnlarged = true },
                    onRetryQr = qrViewModel::retry,
                    onOpenSharingSettings = onOpenSharingSettings,
                    onContinueQuestionnaire = onContinueQuestionnaire,
                    onAskInVisit = onAskInVisit,
                ),
        )
    }
    if (isQrEnlarged) {
        EnlargedQrDialog(
            uiState = qrUiState,
            onDismiss = { isQrEnlarged = false },
            onRetry = qrViewModel::retry,
            onOpenSharingSettings = {
                isQrEnlarged = false
                onOpenSharingSettings()
            },
        )
    }
}

/** 05-01 시트에서 사용자가 누르는 일 묶음 */
internal class HealthCardActions(
    val onClose: () -> Unit,
    val onRetry: () -> Unit,
    val onEdit: () -> Unit,
    val onToggleExpanded: (HealthCardSharingItem) -> Unit,
    val onEnlargeQr: () -> Unit,
    val onRetryQr: () -> Unit,
    val onOpenSharingSettings: () -> Unit,
    val onContinueQuestionnaire: (QuestionnaireItem) -> Unit,
    val onAskInVisit: () -> Unit,
)

@Composable
private fun HealthCardSheetBody(
    uiState: HealthCardUiState,
    qrUiState: QrShortcutUiState,
    isAskingVisit: Boolean,
    actions: HealthCardActions,
) {
    val spacing = ItdamTheme.spacing
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .maxHeightFraction(MAX_HEIGHT_FRACTION)
                .drawBehind {
                    // High fi 세로 그라데이션 #C9DDFF → 흰색, 보이는 시트 아래 끝은 완전한 흰색이 아님
                    drawRect(Brush.verticalGradient(listOf(SheetTopColor, SheetBottomColor), endY = size.height * GRADIENT_END_RATIO))
                }.navigationBarsPadding(),
    ) {
        SheetHandle(modifier = Modifier.align(Alignment.CenterHorizontally))
        SheetHeader(name = uiState.card?.basicInfo?.name, onClose = actions.onClose)
        val card = uiState.card
        when {
            uiState.loadState == LoadState.LoadFailed -> {
                ItdamLoadError(onRetry = actions.onRetry, modifier = Modifier.fillMaxWidth().heightIn(min = EmptyContentHeight))
            }

            card == null -> {
                ItdamLoadingPlaceholder(modifier = Modifier.fillMaxWidth().heightIn(min = EmptyContentHeight))
            }

            else -> {
                Column(
                    modifier =
                        Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(start = spacing.xl, top = spacing.sm, end = spacing.xl, bottom = spacing.xl),
                    verticalArrangement = Arrangement.spacedBy(spacing.lg),
                ) {
                    uiState.firstUnansweredItem?.let { item ->
                        CompleteCardGuide(
                            answeredCount = uiState.answeredCount,
                            onContinue = { actions.onContinueQuestionnaire(item) },
                        )
                    }
                    HealthCardInfoCard(
                        card = card,
                        uiState = uiState,
                        onEdit = actions.onEdit,
                        onToggleExpanded = actions.onToggleExpanded,
                    )
                    HealthCardQrCard(
                        uiState = qrUiState,
                        onEnlarge = actions.onEnlargeQr,
                        onRetry = actions.onRetryQr,
                        onOpenSharingSettings = actions.onOpenSharingSettings,
                    )
                    InVisitButton(onClick = actions.onAskInVisit, enabled = !isAskingVisit)
                }
            }
        }
    }
}

/** 위쪽 손잡이 막대, 닫기는 옆의 [건강카드 닫기]가 있어 화면 읽기에서는 건너뜀 */
@Composable
private fun SheetHandle(modifier: Modifier = Modifier) {
    Box(
        modifier =
            modifier
                .padding(top = ItdamTheme.spacing.md)
                .size(HandleWidth, HandleHeight)
                .background(ItdamTheme.colors.bgInverse, RoundedCornerShape(ItdamTheme.radius.full)),
    )
}

/** 왼쪽 이름과 오른쪽 [건강카드 닫기], 불러오기 전에는 이름 자리만 비움 */
@Composable
private fun SheetHeader(
    name: String?,
    onClose: () -> Unit,
) {
    val typography = ItdamTheme.typography
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                // High fi 좌우 28, 홈 아래 건강 카드 바의 이름과 같은 자리
                .padding(horizontal = HeaderHorizontalPadding, vertical = ItdamTheme.spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text =
                buildAnnotatedString {
                    if (name != null) {
                        append(name)
                        withStyle(typography.regular14.toSpanStyle()) { append(NAME_SUFFIX) }
                    }
                },
            style = typography.semiBold20,
            color = ItdamTheme.colors.textPrimary,
            modifier = Modifier.weight(FILL_REMAINING_WEIGHT).semantics { heading() },
        )
        Box(
            modifier = Modifier.heightIn(min = MinTouchSize).clickable(role = Role.Button, onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = CLOSE_TEXT, style = typography.regular16, color = ItdamTheme.colors.textPrimary)
        }
    }
}

/** 받은 높이의 [fraction]까지만 쓰고, 내용이 짧으면 내용만큼만 차지 */
private fun Modifier.maxHeightFraction(fraction: Float): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = (constraints.maxHeight * fraction).roundToInt()))
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }

private const val CLOSE_TEXT = "건강카드 닫기"
private const val NAME_SUFFIX = " 님"

/** High fi 시트가 화면을 덮는 높이 84.4% */
private const val MAX_HEIGHT_FRACTION = 0.844f

/** High fi 그라데이션이 끝나는 자리, 보이는 시트 높이의 약 1.52배 */
private const val GRADIENT_END_RATIO = 1.517f

// High fi #C9DDFF에 가장 가까운 primary100
private val SheetTopColor = ItdamPalette.primary100
private val SheetBottomColor = ItdamPalette.white

/** High fi 손잡이 53.6 × 4.35 */
private val HandleWidth = 54.dp
private val HandleHeight = 4.dp

private val HeaderHorizontalPadding = 28.dp

/** 불러오는 중과 실패일 때 시트가 납작해지지 않도록 두는 높이 */
private val EmptyContentHeight = 320.dp

private const val LARGE_FONT_SCALE = 2f

private val PreviewHealthCardActions =
    HealthCardActions(
        onClose = {},
        onRetry = {},
        onEdit = {},
        onToggleExpanded = {},
        onEnlargeQr = {},
        onRetryQr = {},
        onOpenSharingSettings = {},
        onContinueQuestionnaire = {},
        onAskInVisit = {},
    )

@Preview
@Composable
private fun HealthCardSheetBodyPreview() {
    ItdamTheme {
        HealthCardSheetBody(
            uiState = PreviewHealthCardUiState,
            qrUiState = PreviewIssuedQr,
            isAskingVisit = false,
            actions = PreviewHealthCardActions,
        )
    }
}

@Preview
@Composable
private fun HealthCardSheetBodyFailedPreview() {
    ItdamTheme {
        HealthCardSheetBody(
            uiState = HealthCardUiState(loadState = LoadState.LoadFailed),
            qrUiState = PreviewIssuedQr,
            isAskingVisit = false,
            actions = PreviewHealthCardActions,
        )
    }
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun HealthCardSheetBodyLargeFontPreview() {
    ItdamTheme {
        HealthCardSheetBody(
            uiState = PreviewHealthCardUiState,
            qrUiState = PreviewIssuedQr,
            isAskingVisit = false,
            actions = PreviewHealthCardActions,
        )
    }
}
