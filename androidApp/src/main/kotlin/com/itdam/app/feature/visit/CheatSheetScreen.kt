package com.itdam.app.feature.visit

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.itdam.app.R
import com.itdam.app.designsystem.component.BorderWidth
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamBottomButton
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamToastHost
import com.itdam.app.designsystem.component.ItdamTopBar
import com.itdam.app.designsystem.component.ItdamUnsavedChangesDialog
import com.itdam.app.designsystem.component.contentPressClickable
import com.itdam.app.designsystem.component.showSaveFailedToast
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.BloodSugarTiming
import com.itdam.app.domain.model.VisitDisease
import com.itdam.app.domain.model.VisitMemo
import com.itdam.app.domain.model.VisitMemoNote
import com.itdam.app.feature.home.dayOfWeekText
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.number
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * 03-05 커닝페이퍼, 진료 중 상태는 적어 둔 질문 · 메모를 보기만 하고 [진료 끝났어요]로 03-09에 감
 * 미리 적는 상태는 질문 · 메모 · 수치를 칸마다 적고 [저장하기]로 저장한 뒤 홈
 * [×]는 진료 흐름을 닫고 홈, [뒤로]는 들어온 화면, 미리 적는 상태에서 저장하지 않은 입력이 있으면 "저장하지 않고 나갈까요?"
 */
@Composable
internal fun CheatSheetScreen(
    visitId: String,
    isWritingAhead: Boolean,
    onVisitFinished: () -> Unit,
    onSaved: () -> Unit,
    onClose: () -> Unit,
    onBack: () -> Unit,
    onOpenSharingSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CheatSheetViewModel = koinViewModel { parametersOf(visitId, isWritingAhead) },
    qrViewModel: QrShortcutViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val qrUiState by qrViewModel.uiState.collectAsState()
    val toastHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val leave: (CheatSheetLeaveTarget) -> Unit = { target ->
        when (target) {
            CheatSheetLeaveTarget.BACK -> onBack()
            CheatSheetLeaveTarget.CLOSE -> onClose()
        }
    }
    val requestLeave: (CheatSheetLeaveTarget) -> Unit = { target -> if (!viewModel.requestLeave(target)) leave(target) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                CheatSheetEvent.Saved -> onSaved()

                // 토스트가 사라지기를 기다리면 다시 눌러 저장에 성공했을 때 이동이 늦어져 따로 띄움
                CheatSheetEvent.SaveFailed -> scope.launch { toastHostState.showSaveFailedToast() }
            }
        }
    }
    BackHandler { requestLeave(CheatSheetLeaveTarget.BACK) }

    CheatSheetScreen(
        uiState = uiState,
        actions =
            CheatSheetActions(
                onVisitFinished = onVisitFinished,
                onClose = { requestLeave(CheatSheetLeaveTarget.CLOSE) },
                onBack = { requestLeave(CheatSheetLeaveTarget.BACK) },
                onRetry = viewModel::load,
                onOpenQr = qrViewModel::open,
            ),
        writingActions =
            CheatSheetWritingActions(
                onChangeItem = viewModel::changeItem,
                onAddItem = viewModel::addItem,
                onClearItem = viewModel::clearItem,
                onFocused = viewModel::consumeFocusTarget,
                onChangeVitals = viewModel::changeVitals,
                onSave = viewModel::save,
            ),
        toastHostState = toastHostState,
        modifier = modifier,
    )

    // 화면정의서 03-06: 시트는 라우트가 아니라 커닝페이퍼 위에 겹치는 상태
    if (qrUiState.isOpen) {
        // 화면을 껐다 켜거나 다른 앱에서 돌아왔을 때 만료된 QR이 남지 않게 함
        LifecycleResumeEffect(qrViewModel) {
            qrViewModel.reissueIfExpired()
            onPauseOrDispose {}
        }
        QrShortcutSheet(
            uiState = qrUiState,
            onDismiss = qrViewModel::close,
            onRetry = qrViewModel::retry,
            onOpenSharingSettings = {
                qrViewModel.close()
                onOpenSharingSettings()
            },
        )
    }

    if (uiState.isMissingDialogOpen) {
        MissingVisitDialog(
            onConfirm = {
                viewModel.dismissMissingDialog()
                onBack()
            },
        )
    }
    uiState.leaveTarget?.let { target ->
        ItdamUnsavedChangesDialog(
            onDismiss = viewModel::dismissLeaveDialog,
            onLeave = {
                viewModel.confirmLeave()
                leave(target)
            },
        )
    }
}

/** 03-05 커닝페이퍼에서 사용자가 누르는 일 묶음 */
private class CheatSheetActions(
    val onVisitFinished: () -> Unit,
    val onClose: () -> Unit,
    val onBack: () -> Unit,
    val onRetry: () -> Unit,
    val onOpenQr: () -> Unit,
)

@Composable
private fun CheatSheetScreen(
    uiState: CheatSheetUiState,
    actions: CheatSheetActions,
    writingActions: CheatSheetWritingActions,
    toastHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val isLoaded = !uiState.isLoading && !uiState.isLoadFailed
    Scaffold(
        // 키보드가 떠도 머리글과 아래 버튼이 보이도록 키보드 위 자리만 씀
        modifier = modifier.imePadding(),
        containerColor = ItdamTheme.colors.bgSurface,
        topBar = {
            ItdamTopBar(
                title = if (uiState.isWritingAhead) WRITING_TITLE else VISITING_TITLE,
                onBack = actions.onBack,
                onClose = actions.onClose,
            )
        },
        bottomBar = {
            when {
                !isLoaded -> {}

                uiState.isWritingAhead -> {
                    VitalsSaveBar(problem = uiState.vitalsProblem, enabled = uiState.canSave, onSave = writingActions.onSave)
                }

                else -> {
                    ItdamBottomButton(text = VISIT_FINISHED, onClick = actions.onVisitFinished)
                }
            }
        },
        snackbarHost = { ItdamToastHost(hostState = toastHostState) },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding).fillMaxSize()
        when {
            uiState.isLoading -> {
                if (uiState.isWritingAhead) {
                    MemoWritingSkeleton(modifier = contentModifier)
                } else {
                    MemoViewingSkeleton(modifier = contentModifier)
                }
            }

            uiState.isLoadFailed -> {
                Box(modifier = contentModifier, contentAlignment = Alignment.Center) {
                    ItdamLoadError(onRetry = actions.onRetry)
                }
            }

            uiState.isWritingAhead -> {
                CheatSheetWritingContent(uiState = uiState, actions = writingActions, modifier = contentModifier)
            }

            else -> {
                VisitingContent(
                    hospitalText = uiState.hospitalText,
                    memo = uiState.memo,
                    onOpenQr = actions.onOpenQr,
                    modifier = contentModifier,
                )
            }
        }
    }
}

/** 진료 중 상태, 제목 · 질문 상자 · 메모 상자 · QR 줄 · 잇담 코치 (High fi 커닝페이퍼) */
@Composable
private fun VisitingContent(
    hospitalText: String,
    memo: VisitMemo,
    onOpenQr: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ItdamTheme.spacing
    // 항목이 적으면 잇담 코치를 화면 아래에 두고, 항목이 많거나 글자가 커져 넘치면 스크롤
    BoxWithConstraints(modifier = modifier) {
        Column(
            modifier =
                Modifier
                    .heightIn(min = maxHeight)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.xl),
        ) {
            // High fi 머리글과 제목 사이 24
            Spacer(modifier = Modifier.height(spacing.xl + spacing.xs))
            Text(
                text = VISITING_HEADLINE,
                style = ItdamTheme.typography.semiBold20,
                color = ItdamTheme.colors.textPrimary,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(modifier = Modifier.height(spacing.sm))
            Text(
                text = "$hospitalText$VISITING_GUIDE_SUFFIX",
                style = ItdamTheme.typography.medium14,
                color = ItdamTheme.colors.textTertiary,
            )
            // High fi 안내와 상자 사이 24
            Spacer(modifier = Modifier.height(spacing.xl + spacing.xs))
            MemoBox(title = QUESTION_TITLE, emptyText = EMPTY_QUESTIONS, items = memo.questions.map { MemoBoxItem(it) })
            Spacer(modifier = Modifier.height(spacing.lg))
            MemoBox(title = NOTE_TITLE, emptyText = EMPTY_NOTES, items = memo.notes.map { it.toBoxItem() })
            Spacer(modifier = Modifier.height(spacing.lg))
            Spacer(modifier = Modifier.weight(FILL_REMAINING_WEIGHT))
            QrShortcutWithCoach(onOpenQr = onOpenQr)
            Spacer(modifier = Modifier.height(spacing.lg))
        }
    }
}

/** 상자 안 항목 한 줄, 메모는 처음 저장한 시각을 오른쪽에 둠 */
private data class MemoBoxItem(
    val text: String,
    val writtenAtText: String? = null,
)

private fun VisitMemoNote.toBoxItem(): MemoBoxItem = MemoBoxItem(text = text, writtenAtText = writtenAt?.memoTimeText())

/** 질문 · 메모 상자, 제목 옆 항목 수와 항목마다 한 줄, 보기만 함 */
@Composable
private fun MemoBox(
    title: String,
    emptyText: String,
    items: List<MemoBoxItem>,
) {
    val colors = ItdamTheme.colors
    val spacing = ItdamTheme.spacing
    // High fi 안쪽 여백 15를 디자인 시스템 lg로, 줄 사이 10을 md로 맞춤
    val shape = RoundedCornerShape(ItdamTheme.radius.lg)
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(colors.bgSurface, shape)
                .border(BorderWidth, colors.borderDefault, shape)
                .padding(spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                style = ItdamTheme.typography.medium16,
                color = colors.textPrimary,
                modifier = Modifier.semantics { heading() },
            )
            // High fi 제목과 건수 사이 6을 디자인 시스템 sm으로 맞춤
            Spacer(modifier = Modifier.size(spacing.sm))
            Text(text = "${items.size}$COUNT_SUFFIX", style = ItdamTheme.typography.medium12, color = colors.textTertiary)
        }
        if (items.isEmpty()) {
            Text(text = emptyText, style = ItdamTheme.typography.medium14, color = colors.textTertiary)
        }
        items.forEach { item -> MemoItemRow(item) }
    }
}

/** 항목 한 줄, 글과 작성 시각이 한 줄에 다 들어가지 않으면 시각을 글 아래로 내림 */
@Composable
private fun MemoItemRow(item: MemoBoxItem) {
    val colors = ItdamTheme.colors
    val spacing = ItdamTheme.spacing
    FlowRow(
        // High fi 칩과 시각 사이 10을 디자인 시스템 md로 맞춤
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        // High fi 글자 gray800을 가장 가까운 textPrimary로, 칩 여백 4 · 5를 xs로 맞춤
        Text(
            text = item.text,
            style = ItdamTheme.typography.medium14,
            color = colors.textPrimary,
            modifier =
                Modifier
                    .background(colors.bgCanvas, RoundedCornerShape(ItdamTheme.radius.xs))
                    .padding(spacing.xs),
        )
        item.writtenAtText?.let { time ->
            Text(
                text = time,
                style = ItdamTheme.typography.medium12,
                color = colors.textDisabled,
                modifier = Modifier.align(Alignment.CenterVertically),
            )
        }
    }
}

/**
 * QR 줄과 잇담 코치를 High fi처럼 좌우로 놓음
 * 글자가 커져 『상세 레포트 QR』이 코치 옆에 한 줄로 들어가지 않으면 QR 줄을 위, 코치를 그 아래 오른쪽에 놓음
 */
@Composable
private fun QrShortcutWithCoach(onOpenQr: () -> Unit) {
    val stackedGap = ItdamTheme.spacing.lg
    Layout(
        content = {
            QrShortcutRow(onClick = onOpenQr)
            CoachHint()
        },
        modifier = Modifier.fillMaxWidth(),
    ) { (qrMeasurable, coachMeasurable), constraints ->
        val width = constraints.maxWidth
        val coach = coachMeasurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
        val besideWidth = width - coach.width
        val isBeside = qrMeasurable.minIntrinsicWidth(constraints.maxHeight) <= besideWidth
        val qrWidth = if (isBeside) besideWidth else width
        val qr = qrMeasurable.measure(constraints.copy(minWidth = qrWidth, maxWidth = qrWidth, minHeight = 0))
        val height = if (isBeside) maxOf(qr.height, coach.height) else qr.height + stackedGap.roundToPx() + coach.height
        layout(width, height) {
            qr.placeRelative(x = 0, y = if (isBeside) height - qr.height else 0)
            coach.placeRelative(x = width - coach.width, y = height - coach.height)
        }
    }
}

/** 『상세 레포트 QR ›』와 안내 문장 (High fi 커닝페이퍼), 누르면 03-06 QR 바로가기 시트 */
@Composable
private fun QrShortcutRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ItdamTheme.colors
    Column(
        modifier =
            modifier.contentPressClickable(
                onClick = onClick,
                touchPadding = PaddingValues(vertical = ItdamTheme.spacing.xs),
            ),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xs),
    ) {
        // 글자의 최소 폭은 가장 긴 낱말의 폭이라, 한 줄 폭을 알려 [QrShortcutWithCoach]가 놓는 방식을 정하게 함
        Row(modifier = Modifier.width(IntrinsicSize.Max), verticalAlignment = Alignment.CenterVertically) {
            Text(text = QR_SHORTCUT_TEXT, style = ItdamTheme.typography.semiBold14, color = colors.textPrimary, softWrap = false)
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right_small),
                contentDescription = null,
                tint = colors.iconDefault,
                modifier = Modifier.size(QrChevronSize),
            )
        }
        PhraseBreakText(text = QR_SHORTCUT_GUIDE, style = ItdamTheme.typography.medium12, color = colors.textTertiary)
    }
}

/** 잇담 코치 캐릭터와 말풍선 『모르겠을 땐 QR을 보여주세요』, 이름표는 그림 아래쪽에 겹침 */
@Composable
private fun CoachHint() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        GradientSpeechBubble(text = COACH_BUBBLE_TEXT)
        Box {
            // 꾸미는 그림이라 화면 읽기에서 건너뜀
            Image(painter = painterResource(R.drawable.img_doctor_qr), contentDescription = null)
            CoachNameTag(modifier = Modifier.offset(x = NameTagOffsetX, y = NameTagOffsetY))
        }
        // 이름표가 그림 아래로 나온 만큼 자리를 둠
        Spacer(modifier = Modifier.height(NameTagOverhang))
    }
}

@Composable
private fun CoachNameTag(modifier: Modifier = Modifier) {
    val colors = ItdamTheme.colors
    val shape = RoundedCornerShape(ItdamTheme.radius.full)
    Row(
        modifier =
            modifier
                .background(colors.bgSurface, shape)
                .border(BorderWidth, colors.borderDefault, shape)
                // High fi 여백 왼쪽 6 · 오른쪽 11 · 위아래 5를 디자인 시스템 sm · md · xs로 맞춤
                .padding(
                    start = ItdamTheme.spacing.sm,
                    end = ItdamTheme.spacing.md,
                    top = ItdamTheme.spacing.xs,
                    bottom = ItdamTheme.spacing.xs,
                ),
        verticalAlignment = Alignment.CenterVertically,
        // High fi 얼굴과 이름 사이 6을 디자인 시스템 sm으로 맞춤
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
    ) {
        Image(
            painter = painterResource(R.drawable.img_doctor_face),
            contentDescription = null,
            modifier = Modifier.size(NameTagFaceSize).clip(CircleShape),
        )
        Text(text = COACH_NAME, style = ItdamTheme.typography.medium12, color = colors.textSecondary)
    }
}

/** 파랑 그라데이션 말풍선, 꼬리가 아래 그림의 머리를 가리키고 몸통과 한 도형이라 색이 이어짐 (High fi 커닝페이퍼) */
@Composable
private fun GradientSpeechBubble(text: String) {
    val radius = ItdamTheme.radius.xl
    Text(
        text = text,
        style = ItdamTheme.typography.semiBold16,
        color = ItdamTheme.colors.textOnColor,
        textAlign = TextAlign.Center,
        modifier =
            Modifier
                .drawWithCache {
                    val bubble =
                        bubblePath(cornerRadius = radius.toPx(), tailWidth = BubbleTailWidth.toPx(), tailHeight = BubbleTailHeight.toPx())
                    val brush =
                        Brush.linearGradient(
                            colors = listOf(BubbleGradientStartColor, BubbleGradientEndColor),
                            start = Offset(x = size.width * GRADIENT_START_X, y = size.height * GRADIENT_START_Y),
                            end = Offset(x = size.width * GRADIENT_END_X, y = size.height * GRADIENT_END_Y),
                        )
                    onDrawBehind { drawPath(path = bubble, brush = brush) }
                }.padding(bottom = BubbleTailHeight)
                // High fi 위 9.55 · 좌우 15.4를 디자인 시스템 sm · lg로 맞춤
                .padding(horizontal = ItdamTheme.spacing.lg, vertical = ItdamTheme.spacing.sm),
    )
}

/** 둥근 몸통과 그 아래 꼬리를 이은 말풍선 모양, 글자가 여러 줄이면 모서리만 둥긂 */
private fun CacheDrawScope.bubblePath(
    cornerRadius: Float,
    tailWidth: Float,
    tailHeight: Float,
): Path {
    val bodyHeight = size.height - tailHeight
    val tailTipX = size.width * TAIL_TIP_X
    val body =
        Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(offset = Offset.Zero, size = Size(width = size.width, height = bodyHeight)),
                    cornerRadius = CornerRadius(cornerRadius.coerceAtMost(bodyHeight / 2)),
                ),
            )
        }
    val tail =
        Path().apply {
            moveTo(tailTipX - tailWidth / 2, bodyHeight)
            lineTo(tailTipX + tailWidth / 2, bodyHeight)
            lineTo(tailTipX, size.height)
            close()
        }
    return Path.combine(operation = PathOperation.Union, path1 = body, path2 = tail)
}

/** 메모 작성 시각 「12.08 (화) 16:32」, 화면정의서 03-05 형식 */
private fun LocalDateTime.memoTimeText(): String =
    "${month.number.twoDigits()}.${day.twoDigits()} (${date.dayOfWeekText()}) ${hour.twoDigits()}:${minute.twoDigits()}"

private fun Int.twoDigits(): String = toString().padStart(TWO_DIGITS, ZERO)

private const val VISITING_TITLE = "진료 메모"
private const val WRITING_TITLE = "진료 메모 작성"
private const val VISITING_HEADLINE = "까먹지 말고 질문하세요"
private const val VISITING_GUIDE_SUFFIX = " 진료 전 작성된 메모에요."
private const val QUESTION_TITLE = "질문"
private const val NOTE_TITLE = "메모"
private const val COUNT_SUFFIX = "개"

// 임시 - 빈 상자 문구 정해지면 교체
private const val EMPTY_QUESTIONS = "적어 둔 질문이 없어요"
private const val EMPTY_NOTES = "적어 둔 메모가 없어요"
private const val QR_SHORTCUT_TEXT = "상세 레포트 QR"
private const val QR_SHORTCUT_GUIDE = "의료진에게 건강정보를\n전송할 수 있어요."
private const val COACH_BUBBLE_TEXT = "모르겠을 땐 QR을 보여주세요"
private const val COACH_NAME = "잇담 코치"
private const val VISIT_FINISHED = "진료 끝났어요"
private const val TWO_DIGITS = 2
private const val ZERO = '0'

private val QrChevronSize = 14.dp
private val NameTagFaceSize = 16.dp

// High fi 이름표 자리, 캐릭터 그림 왼쪽 위 기준 (91, 167)이고 높이 27이라 그림(183) 아래로 11 나옴
private val NameTagOffsetX = 91.dp
private val NameTagOffsetY = 167.dp
private val NameTagOverhang = 11.dp

/** 말풍선 꼬리 크기, High fi 10.45 × 8.55 */
private val BubbleTailWidth = 10.dp
private val BubbleTailHeight = 9.dp

/** 말풍선 폭에서 꼬리 끝의 자리, High fi 폭 217.3 가운데 135 */
private const val TAIL_TIP_X = 0.62f

// High fi 말풍선 217.3 × 49.65 안의 그라데이션 시작 (134.28, 3.26)과 끝 (112.48, 74.65)을 크기에 대한 비율로 옮김
private const val GRADIENT_START_X = 0.62f
private const val GRADIENT_START_Y = 0.07f
private const val GRADIENT_END_X = 0.52f
private const val GRADIENT_END_Y = 1.5f

// High fi 말풍선 그라데이션, 01-01 로그인 화면과 같은 두 색
private val BubbleGradientStartColor = Color(0xFF006AFF)
private val BubbleGradientEndColor = Color(0xFF49B9FF)

private const val LARGE_FONT_SCALE = 2f
private val previewUiState =
    CheatSheetUiState(
        isWritingAhead = false,
        hospitalText = "예시내과",
        memo =
            VisitMemo(
                questions = listOf("여기 아픈데 괜찮은 건가요?", "혈압약은 계속 먹나요?"),
                notes = listOf(VisitMemoNote("약 먹고 머리 아팠음", LocalDateTime(2026, 12, 8, 16, 32))),
            ),
        isLoading = false,
    )
private val previewWritingUiState =
    previewUiState.copy(
        isWritingAhead = true,
        disease = VisitDisease.HYPERTENSION,
        questions = previewUiState.memo.questions,
        notes = previewUiState.memo.notes,
        vitals = VitalsInput(systolicText = "128"),
    )
private val previewActions = CheatSheetActions(onVisitFinished = {}, onClose = {}, onBack = {}, onRetry = {}, onOpenQr = {})
private val previewWritingActions =
    CheatSheetWritingActions(
        onChangeItem = { _, _ -> },
        onAddItem = {},
        onClearItem = {},
        onFocused = {},
        onChangeVitals = {},
        onSave = {},
    )

@Composable
private fun CheatSheetPreview(uiState: CheatSheetUiState) {
    ItdamTheme {
        CheatSheetScreen(
            uiState = uiState,
            actions = previewActions,
            writingActions = previewWritingActions,
            toastHostState = remember { SnackbarHostState() },
        )
    }
}

@Preview
@Composable
private fun CheatSheetVisitingPreview() {
    CheatSheetPreview(previewUiState)
}

@Preview
@Composable
private fun CheatSheetVisitingEmptyPreview() {
    CheatSheetPreview(previewUiState.copy(memo = VisitMemo()))
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun CheatSheetVisitingLargeFontPreview() {
    CheatSheetPreview(previewUiState)
}

@Preview
@Composable
private fun CheatSheetWritingPreview() {
    CheatSheetPreview(previewWritingUiState)
}

@Preview
@Composable
private fun CheatSheetWritingBloodSugarPreview() {
    CheatSheetPreview(
        previewWritingUiState.copy(
            disease = VisitDisease.DIABETES,
            vitals = VitalsInput(bloodSugarText = "1200", bloodSugarTiming = BloodSugarTiming.FASTING),
        ),
    )
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun CheatSheetWritingLargeFontPreview() {
    CheatSheetPreview(previewWritingUiState)
}
