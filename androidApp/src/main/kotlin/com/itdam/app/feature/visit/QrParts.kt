package com.itdam.app.feature.visit

import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.component.ItdamButtonSize
import com.itdam.app.designsystem.component.ItdamButtonType
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamQrCode
import com.itdam.app.designsystem.component.ItdamSkeleton
import com.itdam.app.designsystem.component.SkeletonBlock
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.ShareLinkIssue

/** 큰 QR 상자와 아래 두 줄 안내, 03-06 QR 시트와 05-01의 QR 크게 보기에서 함께 씀 */
@Composable
internal fun QrGuideContent(
    uiState: QrShortcutUiState,
    onRetry: () -> Unit,
    onOpenSharingSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ItdamTheme.spacing
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        QrBox(uiState = uiState, onRetry = onRetry, onOpenSharingSettings = onOpenSharingSettings)
        // High fi QR 상자와 글 사이 32를 xl + md로 맞춤
        Spacer(modifier = Modifier.height(spacing.xl + spacing.md))
        Text(
            text = GUIDE_TITLE,
            style = ItdamTheme.typography.semiBold20,
            color = ItdamTheme.colors.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(modifier = Modifier.height(spacing.sm))
        Text(
            text = SHARE_QR_GUIDE,
            style = ItdamTheme.typography.medium16,
            color = ItdamTheme.colors.textTertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = spacing.xl),
        )
    }
}

/** QR 상자, 발급 결과에 따라 QR · 불러오는 중 · 실패 · 동의 안내 표시 */
@Composable
private fun QrBox(
    uiState: QrShortcutUiState,
    onRetry: () -> Unit,
    onOpenSharingSettings: () -> Unit,
) {
    val issue = uiState.issue
    Box(
        modifier =
            Modifier
                .sizeIn(minWidth = QrBoxSize, minHeight = QrBoxSize)
                .width(QrBoxSize)
                .background(ItdamTheme.colors.bgSurface, RoundedCornerShape(ItdamTheme.radius.xl))
                .padding(ItdamTheme.spacing.lg),
        contentAlignment = Alignment.Center,
    ) {
        when {
            uiState.isLoadFailed -> ItdamLoadError(onRetry = onRetry)
            issue == null -> ItdamSkeleton(modifier = Modifier.size(QrCodeSize)) { SkeletonBlock(modifier = Modifier.size(QrCodeSize)) }
            issue is ShareLinkIssue.Issued -> ItdamQrCode(issue.link.url, SHARE_QR_DESCRIPTION, Modifier.size(QrCodeSize))
            issue == ShareLinkIssue.ConsentRequired -> SharingGuide(SHARE_CONSENT_REQUIRED_TEXT, onOpenSharingSettings)
            issue == ShareLinkIssue.NoVisibleItems -> SharingGuide(SHARE_NO_VISIBLE_ITEMS_TEXT, onOpenSharingSettings)
        }
    }
}

/** QR 대신 보여 주는 안내와 [공개 설정] (화면정의서 03-06 열람 동의 전) */
@Composable
internal fun SharingGuide(
    text: String,
    onOpenSharingSettings: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
    ) {
        Text(
            text = text,
            style = ItdamTheme.typography.medium14,
            color = ItdamTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        ItdamButton(
            text = SHARING_SETTINGS_TEXT,
            onClick = onOpenSharingSettings,
            type = ItdamButtonType.Secondary,
            size = ItdamButtonSize.Small,
        )
    }
}

/** QR이 떠 있는 동안 화면을 가장 밝게 하고 꺼지지 않게 함, 사라지면 원래대로 */
@Composable
internal fun KeepScreenBright() {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window) {
        val previousBrightness = window.attributes.screenBrightness
        window.attributes = window.attributes.apply { screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window.attributes = window.attributes.apply { screenBrightness = previousBrightness }
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}

private const val GUIDE_TITLE = "의료진에게 보여주세요"
internal const val SHARE_QR_GUIDE = "의료진에게 건강정보를 QR로\n빠르게 전송할 수 있어요."
internal const val SHARE_QR_DESCRIPTION = "건강 카드 열람 QR"
internal const val SHARING_SETTINGS_TEXT = "공개 설정"

// 임시 - 열람 동의 안내 문구 정해지면 교체
internal const val SHARE_CONSENT_REQUIRED_TEXT = "의료진 열람에 동의하면 QR이 나와요"

// 화면정의서 05-03 "보여줄 항목이 없어요"
internal const val SHARE_NO_VISIBLE_ITEMS_TEXT = "보여줄 항목이 없어요"

/** High fi QR 상자 250.67, 그 안 QR 197 */
private val QrBoxSize = 251.dp
private val QrCodeSize = 197.dp
