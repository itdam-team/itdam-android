package com.itdam.app.feature.healthcard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.itdam.app.designsystem.component.DragSheetState
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamDragSheet
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.component.contentPressClickable
import com.itdam.app.designsystem.component.rememberSkeletonAppearance
import com.itdam.app.designsystem.theme.HealthCardTopColor
import com.itdam.app.designsystem.theme.ItdamPalette
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.HealthCardSharingItem
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.feature.questionnaire.LoadState
import com.itdam.app.feature.visit.QrShortcutUiState
import com.itdam.app.feature.visit.QrShortcutViewModel
import kotlin.math.roundToInt

/**
 * 02-01 홈 위에 펼쳐지는 05-01 건강 카드 시트 (High fi 건강 카드)
 * 홈 아래 건강 카드 바에서 이어져 [sheetState]를 따라 올라오고, 불러오기 전에는 바에 있던 이름 [userName]을 그대로 보여 줌
 * [건강카드 닫기] · 아래로 밀기 · 어두운 바깥으로 닫음, 휴대폰의 뒤로 가기는 홈에서 처리
 * [현재 진료중이신가요?]는 [onAskInVisit]으로 03-03 팝업을 열고, 오늘 진료를 조회하는 동안([isAskingVisit])은 꺼짐
 * 안쪽 버튼은 시트가 다 펼쳐졌고 [acceptsInput]일 때만 받음, 끌기와 [건강카드 닫기]는 언제나 됨
 * 내용만큼 올라오고 화면의 [MAX_HEIGHT_FRACTION]을 넘으면 맨 아래 [현재 진료중이신가요?]는 그대로 두고 그 위에서만 스크롤
 */
@Composable
internal fun HealthCardSheet(
    sheetState: DragSheetState,
    userName: String?,
    viewModel: HealthCardViewModel,
    qrViewModel: QrShortcutViewModel,
    onEdit: () -> Unit,
    onOpenSharingSettings: () -> Unit,
    onContinueQuestionnaire: (QuestionnaireItem) -> Unit,
    onAskInVisit: () -> Unit,
    isAskingVisit: Boolean,
    acceptsInput: () -> Boolean,
) {
    val uiState by viewModel.uiState.collectAsState()
    val qrUiState by qrViewModel.uiState.collectAsState()
    var isQrEnlarged by rememberSaveable { mutableStateOf(false) }
    // 바를 두 번 누르면 올라오는 시트의 버튼이 눌리므로 다 펼쳐진 뒤에만 받음
    val onReady: (action: () -> Unit) -> Unit = { action -> if (sheetState.isExpanded && acceptsInput()) action() }
    // 다른 화면에서 돌아와 다시 그려지면, 바뀐 동의와 공개 항목이 바로 반영되도록 QR을 새로 받음
    LaunchedEffect(qrViewModel) { qrViewModel.resume() }
    // 화면을 껐다 켜거나 다른 앱에서 돌아왔을 때 만료된 QR이 남지 않게 함
    LifecycleResumeEffect(qrViewModel) {
        // 화면이 넘어가는 도중에 돌아오면 홈이 새로 그려지지 않아, 멈춘 발급을 여기서도 이어 감
        qrViewModel.resume()
        qrViewModel.reissueIfExpired()
        onPauseOrDispose {}
    }
    ItdamDragSheet(state = sheetState, title = SHEET_TITLE) {
        HealthCardSheetBody(
            uiState = uiState,
            qrUiState = qrUiState,
            isAskingVisit = isAskingVisit,
            userName = userName,
            progress = { sheetState.progress },
            actions =
                HealthCardActions(
                    onClose = sheetState::collapse,
                    onRetry = { onReady(viewModel::load) },
                    onEdit = { onReady(onEdit) },
                    onToggleExpanded = { item -> onReady { viewModel.toggleExpanded(item) } },
                    onEnlargeQr = { onReady { isQrEnlarged = true } },
                    onRetryQr = { onReady(qrViewModel::retry) },
                    onOpenSharingSettings = { onReady(onOpenSharingSettings) },
                    onContinueQuestionnaire = { item -> onReady { onContinueQuestionnaire(item) } },
                    onAskInVisit = { onReady(onAskInVisit) },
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
    userName: String? = null,
    progress: () -> Float = { 1f },
) {
    val spacing = ItdamTheme.spacing
    val isWaitingCard = uiState.card == null && uiState.loadState != LoadState.LoadFailed
    val isWaitingQr = qrUiState.issue == null && !qrUiState.isLoadFailed
    val skeletonAppearance = rememberSkeletonAppearance(isLoading = isWaitingCard || isWaitingQr)
    // 바와 시트의 이름이 같은 자리에서 이어지도록, 접힌 쪽일수록 시트의 내용을 바의 이름 높이까지 올려 둠
    var nameTop by remember { mutableFloatStateOf(0f) }
    val barNameTop = with(LocalDensity.current) { spacing.xl.toPx() }
    val liftToBar = Modifier.graphicsLayer { translationY = (barNameTop - nameTop) * (1f - progress()) }
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .maxHeightFraction(MAX_HEIGHT_FRACTION)
                .drawBehind {
                    // High fi 세로 그라데이션 하늘색 → 흰색, 보이는 시트 아래 끝은 완전한 흰색이 아님
                    drawRect(Brush.verticalGradient(listOf(HealthCardTopColor, SheetBottomColor), endY = size.height * GRADIENT_END_RATIO))
                }.navigationBarsPadding(),
    ) {
        SheetHandle(modifier = Modifier.align(Alignment.CenterHorizontally).graphicsLayer { alpha = progress() })
        SheetHeader(
            name = uiState.card?.basicInfo?.name ?: userName,
            onClose = actions.onClose,
            onNamePlaced = { nameTop = it },
            modifier = liftToBar,
        )
        val card = uiState.card
        when {
            uiState.loadState == LoadState.LoadFailed -> {
                ItdamLoadError(onRetry = actions.onRetry, modifier = Modifier.fillMaxWidth().heightIn(min = EmptyContentHeight))
            }

            card == null -> {
                HealthCardSkeleton(appearance = skeletonAppearance)
            }

            else -> {
                Column(
                    modifier =
                        liftToBar
                            .weight(FILL_REMAINING_WEIGHT, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(start = spacing.xl, top = spacing.sm, end = spacing.xl, bottom = spacing.lg),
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
                        skeletonAppearance = skeletonAppearance,
                    )
                }
                InVisitButton(
                    onClick = actions.onAskInVisit,
                    enabled = !isAskingVisit,
                    modifier = liftToBar.padding(start = spacing.xl, end = spacing.xl, bottom = sheetBottomPadding()),
                )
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

/** 왼쪽 이름과 오른쪽 [건강카드 닫기], 이름이 없으면 그 자리만 비움, 이름의 위치는 [onNamePlaced]로 알림 */
@Composable
private fun SheetHeader(
    name: String?,
    onClose: () -> Unit,
    onNamePlaced: (top: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val typography = ItdamTheme.typography
    val verticalPadding = ItdamTheme.spacing.xs
    val paddingTop = with(LocalDensity.current) { verticalPadding.toPx() }
    var rowTop by remember { mutableFloatStateOf(0f) }
    Row(
        modifier =
            Modifier
                // 올려 둔 거리가 섞이지 않도록 받은 modifier보다 바깥에서 잼
                .onPlaced { rowTop = it.positionInParent().y }
                .then(modifier)
                .fillMaxWidth()
                // High fi 좌우 28, 홈 아래 건강 카드 바의 이름과 같은 자리
                .padding(horizontal = HeaderHorizontalPadding, vertical = verticalPadding),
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
            modifier =
                Modifier
                    .weight(FILL_REMAINING_WEIGHT)
                    .semantics { heading() }
                    .onPlaced { onNamePlaced(rowTop + paddingTop + it.positionInParent().y) },
        )
        Box(
            modifier = Modifier.heightIn(min = MinTouchSize).contentPressClickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = CLOSE_TEXT, style = typography.regular16, color = ItdamTheme.colors.textPrimary)
        }
    }
}

/** 맨 아래 버튼 밑의 여백, 내비게이션 바가 있으면 그 높이만큼 이미 떨어져 있어 줄임 */
@Composable
private fun sheetBottomPadding(): Dp {
    val navigationBarHeight = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return if (navigationBarHeight > 0.dp) ItdamTheme.spacing.sm else ItdamTheme.spacing.xl
}

/** 받은 높이의 [fraction]까지만 쓰고, 내용이 짧으면 내용만큼만 차지 */
private fun Modifier.maxHeightFraction(fraction: Float): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = (constraints.maxHeight * fraction).roundToInt()))
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }

/** 시트가 열릴 때 화면 읽기가 읽는 이름 */
private const val SHEET_TITLE = "건강 카드"
private const val CLOSE_TEXT = "건강카드 닫기"
private const val NAME_SUFFIX = " 님"

/** 시트가 화면을 덮는 최대 높이, High fi는 84.4%지만 세로가 짧은 휴대폰에서도 내용이 한 화면에 들어오도록 더 올림 */
private const val MAX_HEIGHT_FRACTION = 0.93f

/** High fi 그라데이션이 끝나는 자리, 보이는 시트 높이의 약 1.52배 */
private const val GRADIENT_END_RATIO = 1.517f

private val SheetBottomColor = ItdamPalette.white

/** High fi 손잡이 53.6 × 4.35 */
private val HandleWidth = 54.dp
private val HandleHeight = 4.dp

private val HeaderHorizontalPadding = 28.dp

/** 불러오지 못했을 때 시트가 납작해지지 않도록 두는 높이 */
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
