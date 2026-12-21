package com.itdam.app.feature.visit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.itdam.app.designsystem.component.ComponentPreviews
import com.itdam.app.designsystem.component.ItdamDialogBox
import com.itdam.app.designsystem.component.ItdamDialogButtons
import com.itdam.app.designsystem.component.ItdamDialogWindow
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.VisitCard
import com.itdam.app.domain.model.VisitCardStatus
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.koin.compose.viewmodel.koinViewModel

/**
 * 03-03 진료 확인 팝업, 05-01 건강 카드 시트 위에서 오늘 진료가 맞는지 물음
 * [맞아요]는 [onConfirm], [이 진료가 아니에요]와 물어볼 진료가 없을 때는 [onSelectOther], 바깥이나 뒤로 가기는 [onDismiss]
 */
@Composable
internal fun VisitConfirmDialog(
    onConfirm: (visitId: String) -> Unit,
    onSelectOther: () -> Unit,
    onDismiss: () -> Unit,
    viewModel: VisitConfirmViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    DisposableEffect(viewModel) {
        viewModel.load()
        onDispose { viewModel.reset() }
    }
    val currentOnSelectOther by rememberUpdatedState(onSelectOther)
    LaunchedEffect(uiState) {
        if (uiState == VisitConfirmUiState.NothingToAsk) currentOnSelectOther()
    }

    val visit = (uiState as? VisitConfirmUiState.Asking)?.visit ?: return
    ItdamDialogWindow(onDismiss = onDismiss) {
        VisitConfirmContent(visit = visit, onConfirm = { onConfirm(visit.id) }, onSelectOther = onSelectOther)
    }
}

@Composable
private fun VisitConfirmContent(
    visit: VisitCard,
    onConfirm: () -> Unit,
    onSelectOther: () -> Unit,
) {
    val spacing = ItdamTheme.spacing
    ItdamDialogBox(
        buttons = {
            ItdamDialogButtons(
                dismissText = NOT_THIS_VISIT_TEXT,
                onDismiss = onSelectOther,
                confirmText = CONFIRM_TEXT,
                onConfirm = onConfirm,
            )
        },
    ) {
        Text(text = QUESTION_TEXT, style = ItdamTheme.typography.semiBold16, color = ItdamTheme.colors.textPrimary)
        // High fi 질문과 진료 상자 사이 14를 디자인 시스템 lg로 맞춤
        Spacer(modifier = Modifier.height(spacing.lg))
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(ItdamTheme.colors.bgCanvas, RoundedCornerShape(ItdamTheme.radius.md))
                    // High fi 위아래 15를 디자인 시스템 lg로 맞춤
                    .padding(spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            Text(
                text = visit.hospitalName,
                style = ItdamTheme.typography.semiBold20,
                color = ItdamTheme.colors.textPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = visit.visitDateTimeText(separator = VISIT_TIME_SPACE),
                style = ItdamTheme.typography.medium14,
                color = ItdamTheme.colors.textTertiary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private const val QUESTION_TEXT = "이 진료가 맞나요?"
private const val NOT_THIS_VISIT_TEXT = "이 진료가 아니에요"
private const val CONFIRM_TEXT = "맞아요"

private val previewVisit =
    VisitCard(
        id = "preview",
        date = LocalDate(year = 2026, month = 11, day = 22),
        time = LocalTime(hour = 14, minute = 0),
        hospitalName = "예시내과",
        status = VisitCardStatus.VISIT_DAY,
    )

@ComponentPreviews
@Composable
private fun VisitConfirmDialogPreview() {
    ItdamTheme {
        Column(modifier = Modifier.background(ItdamTheme.colors.bgCanvas).padding(ItdamTheme.spacing.xl)) {
            VisitConfirmContent(visit = previewVisit, onConfirm = {}, onSelectOther = {})
        }
    }
}
