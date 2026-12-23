package com.itdam.app.feature.visit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.component.ScrimColor
import com.itdam.app.designsystem.theme.ItdamPalette
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.ShareLink
import com.itdam.app.domain.model.ShareLinkIssue
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * 03-06 QR 바로가기 시트, 03-05 커닝페이퍼 위에 겹쳐 QR과 안내 문구 표시 (High fi 진료 메모 QR)
 * 닫기 버튼 없이 끌어내리기 · 바깥 누르기 · 뒤로 가기로 닫힘, 열려 있는 동안 화면 밝기를 올리고 화면 꺼짐을 막음
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QrShortcutSheet(
    uiState: QrShortcutUiState,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    onOpenSharingSettings: () -> Unit,
) {
    KeepScreenBright()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val closeSheet: () -> Unit = {
        scope.launch { sheetState.hide() }.invokeOnCompletion { if (!sheetState.isVisible) onDismiss() }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        // High fi 위 모서리 40을 디자인 시스템 xxl로 맞춤, 바탕은 그라데이션이라 안쪽에서 그림
        shape = RoundedCornerShape(topStart = ItdamTheme.radius.xxl, topEnd = ItdamTheme.radius.xxl),
        containerColor = Color.Transparent,
        scrimColor = ScrimColor,
        dragHandle = null,
        // 그라데이션 바탕이 내비게이션 막대 뒤까지 깔리도록 아래 여백은 안쪽에서 둠
        contentWindowInsets = { WindowInsets(0) },
    ) {
        QrSheetBody(uiState = uiState, onClose = closeSheet, onRetry = onRetry, onOpenSharingSettings = onOpenSharingSettings)
    }
}

@Composable
private fun QrSheetBody(
    uiState: QrShortcutUiState,
    onClose: () -> Unit,
    onRetry: () -> Unit,
    onOpenSharingSettings: () -> Unit,
) {
    val spacing = ItdamTheme.spacing
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .drawBehind {
                    // High fi 세로 그라데이션 #C9DDFF 0% → 흰색 136%, 시트 아래 끝은 완전한 흰색이 아님
                    drawRect(Brush.verticalGradient(listOf(SheetTopColor, SheetBottomColor), endY = size.height * GRADIENT_END_RATIO))
                }.navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SheetHandle(onClose = onClose)
        // High fi 손잡이 칸과 내용 사이 60을 디자인 시스템 xl 세 번으로 맞춤
        Spacer(modifier = Modifier.height(spacing.xl * CONTENT_TOP_XL_COUNT))
        QrGuideContent(uiState = uiState, onRetry = onRetry, onOpenSharingSettings = onOpenSharingSettings)
        Spacer(modifier = Modifier.height(spacing.xl * CONTENT_TOP_XL_COUNT))
    }
}

/** 위쪽 손잡이 막대, 화면 읽기에서는 '닫기' 동작으로 시트를 닫음 */
@Composable
private fun SheetHandle(onClose: () -> Unit) {
    Box(
        modifier =
            Modifier
                .padding(top = ItdamTheme.spacing.md)
                .size(HandleWidth, HandleHeight)
                .background(ItdamTheme.colors.bgInverse, RoundedCornerShape(ItdamTheme.radius.full))
                .semantics {
                    onClick(label = CLOSE_LABEL) {
                        onClose()
                        true
                    }
                },
    )
}

private const val CLOSE_LABEL = "닫기"
private const val CONTENT_TOP_XL_COUNT = 3
private const val GRADIENT_END_RATIO = 1.3636f

// High fi #C9DDFF에 가장 가까운 primary100
private val SheetTopColor = ItdamPalette.primary100
private val SheetBottomColor = ItdamPalette.white

/** High fi 손잡이 84 × 6 */
private val HandleWidth = 84.dp
private val HandleHeight = 6.dp

private const val LARGE_FONT_SCALE = 2f
private val previewIssued =
    QrShortcutUiState(
        isOpen = true,
        issue =
            ShareLinkIssue.Issued(
                ShareLink(
                    url = "https://itdam.example/r/preview",
                    expiresAt = Instant.parse("2026-11-20T01:10:00Z"),
                    validFor = 10.minutes,
                ),
            ),
    )

@Preview
@Composable
private fun QrSheetBodyPreview() {
    ItdamTheme { QrSheetBody(uiState = previewIssued, onClose = {}, onRetry = {}, onOpenSharingSettings = {}) }
}

@Preview
@Composable
private fun QrSheetBodyConsentRequiredPreview() {
    ItdamTheme {
        QrSheetBody(
            uiState = QrShortcutUiState(isOpen = true, issue = ShareLinkIssue.ConsentRequired),
            onClose = {},
            onRetry = {},
            onOpenSharingSettings = {},
        )
    }
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun QrSheetBodyLargeFontPreview() {
    ItdamTheme {
        QrSheetBody(
            uiState = QrShortcutUiState(isOpen = true, issue = ShareLinkIssue.NoVisibleItems),
            onClose = {},
            onRetry = {},
            onOpenSharingSettings = {},
        )
    }
}
