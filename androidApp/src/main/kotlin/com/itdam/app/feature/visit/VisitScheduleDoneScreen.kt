package com.itdam.app.feature.visit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.component.ItdamBottomButton
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamTopBar
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.VisitSchedule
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
        bottomBar = { ItdamBottomButton(text = VISIT_DONE_GO_HOME, onClick = onGoHome) },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding).fillMaxSize()
        val schedule = uiState.schedule
        when {
            uiState.isLoading -> {
                VisitScheduleDoneSkeleton(modifier = contentModifier)
            }

            schedule == null -> {
                Box(modifier = contentModifier, contentAlignment = Alignment.Center) {
                    ItdamLoadError(onRetry = onRetry)
                }
            }

            else -> {
                VisitDoneContent(bubbleText = BUBBLE_TEXT, title = DONE_TITLE, guide = DONE_GUIDE, modifier = contentModifier) {
                    // High fi 안내와 카드 사이 38을 디자인 시스템 xl 두 번으로 맞춤
                    Spacer(modifier = Modifier.height(ItdamTheme.spacing.xl + ItdamTheme.spacing.xl))
                    ScheduleCard(schedule = schedule)
                }
            }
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
                // High fi 카드 폭 308에 가깝게 화면 여백 안쪽으로 좌우 xl + sm을 더 둠
                .padding(horizontal = spacing.xl + spacing.sm)
                .background(colors.bgCanvas, shape)
                // High fi 좌우 15를 디자인 시스템 lg로 맞춤
                .padding(horizontal = spacing.lg, vertical = spacing.xl),
    ) {
        Text(
            text = CARD_TAG,
            style = ItdamTheme.typography.medium12,
            color = colors.textSecondary,
            modifier =
                Modifier
                    .background(colors.bgSurface, RoundedCornerShape(ItdamTheme.radius.full))
                    .padding(horizontal = spacing.sm, vertical = spacing.xxs),
        )
        // High fi 표시와 병원 줄 사이 30을 xl + sm, 줄 사이 13과 들여쓰기 10을 md와 sm으로 맞춤
        Spacer(modifier = Modifier.height(spacing.xl + spacing.sm))
        Column(
            modifier = Modifier.padding(horizontal = spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            CardRow(label = HOSPITAL_LABEL, value = schedule.hospitalText)
            CardRow(label = DATE_LABEL, value = schedule.date.toCardText())
        }
    }
}

/** 카드의 이름표와 값, 글자가 커져 한 줄에 들어가지 않으면 값을 아랫줄로 내림 */
@Composable
private fun CardRow(
    label: String,
    value: String,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xs),
    ) {
        Text(
            text = label,
            style = ItdamTheme.typography.medium16,
            color = ItdamTheme.colors.textTertiary,
            modifier = Modifier.padding(end = ItdamTheme.spacing.lg),
        )
        Text(text = value, style = ItdamTheme.typography.semiBold16, color = ItdamTheme.colors.textPrimary)
    }
}

// High fi 카드의 "2026년 12월 24일" 형식
private fun LocalDate.toCardText(): String = "$year$YEAR_SUFFIX ${month.number}$MONTH_SUFFIX $day$DAY_SUFFIX"

private const val BUBBLE_TEXT = "진료때 봬요"
private const val DONE_TITLE = "진료 일정이 등록되었어요"
private const val DONE_GUIDE = "잇담 코치와 진료 전 준비를 해보세요"
private const val CARD_TAG = "진료 등록"
private const val HOSPITAL_LABEL = "병원"
private const val DATE_LABEL = "진료 방문일"
private const val YEAR_SUFFIX = "년"
private const val MONTH_SUFFIX = "월"
private const val DAY_SUFFIX = "일"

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
