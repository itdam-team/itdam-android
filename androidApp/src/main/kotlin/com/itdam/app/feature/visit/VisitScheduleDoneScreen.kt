package com.itdam.app.feature.visit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.itdam.app.R
import com.itdam.app.designsystem.component.BorderWidth
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamBottomButton
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamLoadingPlaceholder
import com.itdam.app.designsystem.component.ItdamTopBar
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.VisitSchedule
import com.itdam.app.feature.home.homeShadow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * 03-02 새 진료 일정을 저장한 뒤의 등록 완료 화면 (High fi 진료 추가 완료, 화면정의서에 번호 없음)
 * 방금 저장한 일정의 병원과 방문일을 보여 주고 [홈으로]로 홈에 감
 */
@Composable
internal fun VisitScheduleDoneScreen(
    visitId: String,
    onGoHome: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: VisitScheduleDoneViewModel = koinViewModel { parametersOf(visitId) },
) {
    val uiState by viewModel.uiState.collectAsState()
    VisitScheduleDoneScreen(
        uiState = uiState,
        onGoHome = onGoHome,
        onBack = onBack,
        onRetry = viewModel::load,
        modifier = modifier,
    )
}

@Composable
private fun VisitScheduleDoneScreen(
    uiState: VisitScheduleDoneUiState,
    onGoHome: () -> Unit,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = ItdamTheme.colors.bgSurface,
        // High fi 머리글은 뒤로 버튼만 있고 제목 없음
        topBar = { ItdamTopBar(title = "", onBack = onBack) },
        bottomBar = { ItdamBottomButton(text = GO_HOME, onClick = onGoHome) },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding).fillMaxSize()
        val schedule = uiState.schedule
        when {
            uiState.isLoading -> {
                ItdamLoadingPlaceholder(modifier = contentModifier)
            }

            schedule == null -> {
                Box(modifier = contentModifier, contentAlignment = Alignment.Center) {
                    ItdamLoadError(onRetry = onRetry)
                }
            }

            else -> {
                DoneContent(schedule = schedule, modifier = contentModifier)
            }
        }
    }
}

@Composable
private fun DoneContent(
    schedule: VisitSchedule,
    modifier: Modifier = Modifier,
) {
    val spacing = ItdamTheme.spacing
    // 01-13 단계 완료와 같게 화면 높이를 채운 뒤 가운데에 두고, 글자가 커져 넘치면 스크롤
    BoxWithConstraints(modifier = modifier) {
        Column(
            modifier =
                Modifier
                    .heightIn(min = maxHeight)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(all = spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.weight(FILL_REMAINING_WEIGHT))
            SpeechBubble(text = BUBBLE_TEXT)
            // High fi 말풍선과 그림 사이 15를 디자인 시스템 lg로 맞춤
            Spacer(modifier = Modifier.height(spacing.lg))
            // 꾸미는 그림이라 화면 읽기에서 건너뜀, 01-13 단계 완료와 같은 캐릭터
            Image(painter = painterResource(R.drawable.img_doctor_done), contentDescription = null)
            // High fi 26, 간격 토큰에 맞는 값이 없어 xl + xs로 맞춤 (01-13과 같음)
            Spacer(modifier = Modifier.height(spacing.xl + spacing.xs))
            Text(
                text = DONE_TITLE,
                style = ItdamTheme.typography.semiBold20,
                color = ItdamTheme.colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(modifier = Modifier.height(spacing.sm))
            Text(
                text = DONE_GUIDE,
                style = ItdamTheme.typography.medium14,
                color = ItdamTheme.colors.textTertiary,
                textAlign = TextAlign.Center,
            )
            // High fi 안내와 카드 사이 38을 디자인 시스템 xl 두 번으로 맞춤
            Spacer(modifier = Modifier.height(spacing.xl + spacing.xl))
            ScheduleCard(schedule = schedule)
            Spacer(modifier = Modifier.weight(FILL_REMAINING_WEIGHT))
        }
    }
}

/** 파란 테두리 말풍선, 아래 가운데에 꼬리 (High fi 진료 추가 완료) */
@Composable
private fun SpeechBubble(text: String) {
    val colors = ItdamTheme.colors
    val shape = RoundedCornerShape(ItdamTheme.radius.xl)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = text,
            style = ItdamTheme.typography.semiBold16,
            color = colors.textBrand,
            textAlign = TextAlign.Center,
            modifier =
                Modifier
                    .background(colors.bgSurface, shape)
                    .border(BorderWidth, colors.borderBrand, shape)
                    .padding(horizontal = ItdamTheme.spacing.xl, vertical = ItdamTheme.spacing.sm),
        )
        // 꼬리를 테두리 한 줄만큼 위로 올려 말풍선 테두리와 이어지게 함
        Canvas(modifier = Modifier.size(width = BubbleTailWidth, height = BubbleTailHeight).offset(y = -BorderWidth)) {
            val tail =
                Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width / 2, size.height)
                    lineTo(size.width, 0f)
                }
            drawPath(tail, color = colors.bgSurface)
            drawPath(tail, color = colors.borderBrand, style = Stroke(width = BorderWidth.toPx()))
        }
    }
}

/** 저장한 일정 카드, "진료 등록" 표시와 병원 · 진료 방문일 (High fi 진료 추가 완료) */
@Composable
private fun ScheduleCard(schedule: VisitSchedule) {
    val colors = ItdamTheme.colors
    val spacing = ItdamTheme.spacing
    val shape = RoundedCornerShape(ItdamTheme.radius.xxl)
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                // High fi 카드 폭 302에 가깝게 화면 여백 안쪽으로 좌우 xl을 더 둠
                .padding(horizontal = spacing.xl)
                .homeShadow(shape)
                .background(colors.bgCanvas, shape)
                .padding(all = spacing.xl),
        // High fi 줄 사이 10을 디자인 시스템 md로 맞춤
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Text(
            text = CARD_TAG,
            style = ItdamTheme.typography.medium12,
            color = colors.textSecondary,
            modifier =
                Modifier
                    .background(colors.bgSurfaceSubtle, RoundedCornerShape(ItdamTheme.radius.full))
                    .padding(horizontal = spacing.sm, vertical = spacing.xxs),
        )
        CardRow(label = HOSPITAL_LABEL, value = schedule.hospitalText)
        CardRow(label = DATE_LABEL, value = schedule.date.toCardText())
    }
}

@Composable
private fun CardRow(
    label: String,
    value: String,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg)) {
        Text(text = label, style = ItdamTheme.typography.medium16, color = ItdamTheme.colors.textTertiary)
        Text(
            text = value,
            style = ItdamTheme.typography.semiBold16,
            color = ItdamTheme.colors.textPrimary,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
        )
    }
}

// High fi 카드의 "2026년 12월 24일" 형식
private fun LocalDate.toCardText(): String = "$year$YEAR_SUFFIX ${month.number}$MONTH_SUFFIX $day$DAY_SUFFIX"

private const val GO_HOME = "홈으로"
private const val BUBBLE_TEXT = "진료때 봬요"
private const val DONE_TITLE = "진료 일정이 등록되었어요"
private const val DONE_GUIDE = "잇담 코치와 진료 전 준비를 해보세요"
private const val CARD_TAG = "진료 등록"
private const val HOSPITAL_LABEL = "병원"
private const val DATE_LABEL = "진료 방문일"
private const val YEAR_SUFFIX = "년"
private const val MONTH_SUFFIX = "월"
private const val DAY_SUFFIX = "일"

/** 말풍선 꼬리 크기, High fi 말풍선 높이 50.19에서 몸통 41.09를 뺀 9 */
private val BubbleTailWidth = 12.dp
private val BubbleTailHeight = 9.dp

private const val LARGE_FONT_SCALE = 2f
private val previewSchedule = VisitSchedule(hospitalText = "예시내과", date = LocalDate(year = 2026, month = 12, day = 24))

@Preview
@Composable
private fun VisitScheduleDoneScreenPreview() {
    ItdamTheme {
        VisitScheduleDoneScreen(
            uiState = VisitScheduleDoneUiState(schedule = previewSchedule, isLoading = false),
            onGoHome = {},
            onBack = {},
            onRetry = {},
        )
    }
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun VisitScheduleDoneScreenLargeFontPreview() {
    ItdamTheme {
        VisitScheduleDoneScreen(
            uiState = VisitScheduleDoneUiState(schedule = previewSchedule, isLoading = false),
            onGoHome = {},
            onBack = {},
            onRetry = {},
        )
    }
}
