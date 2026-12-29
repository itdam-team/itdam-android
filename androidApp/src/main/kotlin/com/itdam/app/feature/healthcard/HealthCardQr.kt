package com.itdam.app.feature.healthcard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.itdam.app.R
import com.itdam.app.designsystem.component.ComponentPreviewSurface
import com.itdam.app.designsystem.component.ComponentPreviews
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamQrCode
import com.itdam.app.designsystem.component.ItdamSkeleton
import com.itdam.app.designsystem.component.ItdamTopBar
import com.itdam.app.designsystem.component.SkeletonAppearance
import com.itdam.app.designsystem.component.SkeletonBlock
import com.itdam.app.designsystem.component.contentPressClickable
import com.itdam.app.designsystem.component.rememberSkeletonAppearance
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.ShareLink
import com.itdam.app.domain.model.ShareLinkIssue
import com.itdam.app.feature.home.homeShadow
import com.itdam.app.feature.visit.KeepScreenBright
import com.itdam.app.feature.visit.PhraseBreakText
import com.itdam.app.feature.visit.QrGuideContent
import com.itdam.app.feature.visit.QrShortcutUiState
import com.itdam.app.feature.visit.SHARE_CONSENT_REQUIRED_TEXT
import com.itdam.app.feature.visit.SHARE_NO_VISIBLE_ITEMS_TEXT
import com.itdam.app.feature.visit.SHARE_QR_DESCRIPTION
import com.itdam.app.feature.visit.SHARE_QR_GUIDE
import com.itdam.app.feature.visit.SHARING_SETTINGS_TEXT
import com.itdam.app.feature.visit.SharingGuide
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * 열람 QR 카드, 누르면 [onEnlarge]로 QR 크게 보기, 아래 [공개 설정]은 05-03으로 이동
 * 동의 전이거나 보여 줄 항목이 없으면 QR 대신 안내와 [공개 설정], 발급에 실패하면 이 카드에만 다시 시도 표시
 * [skeletonAppearance]는 앞에 보이던 건강 카드 전체의 뼈대와 함께 써서, 카드 내용이 먼저 나와도 QR 자리의 뼈대가 이어서 보임
 */
@Composable
internal fun HealthCardQrCard(
    uiState: QrShortcutUiState,
    onEnlarge: () -> Unit,
    onRetry: () -> Unit,
    onOpenSharingSettings: () -> Unit,
    modifier: Modifier = Modifier,
    skeletonAppearance: SkeletonAppearance = rememberSkeletonAppearance(),
) {
    val shape = RoundedCornerShape(ItdamTheme.radius.xxl)
    val issue = uiState.issue
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .homeShadow(shape)
                .clip(shape)
                .background(ItdamTheme.colors.bgSurface, shape)
                .clickable(enabled = issue is ShareLinkIssue.Issued && !uiState.isLoadFailed, role = Role.Button, onClick = onEnlarge)
                // High fi 안쪽 여백 24를 xl로 맞춤
                .padding(ItdamTheme.spacing.xl),
        contentAlignment = Alignment.Center,
    ) {
        when {
            uiState.isLoadFailed -> ItdamLoadError(onRetry = onRetry)
            issue == ShareLinkIssue.ConsentRequired -> SharingGuide(SHARE_CONSENT_REQUIRED_TEXT, onOpenSharingSettings)
            issue == ShareLinkIssue.NoVisibleItems -> SharingGuide(SHARE_NO_VISIBLE_ITEMS_TEXT, onOpenSharingSettings)
            else -> IssuedQrRow((issue as? ShareLinkIssue.Issued)?.link?.url, skeletonAppearance, onOpenSharingSettings)
        }
    }
}

/** 왼쪽 작은 QR과 오른쪽 안내, 발급을 기다리는 동안([url]이 null)은 QR 자리만 비움 */
@Composable
private fun IssuedQrRow(
    url: String?,
    skeletonAppearance: SkeletonAppearance,
    onOpenSharingSettings: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xl)) {
        if (url == null) {
            ItdamSkeleton(modifier = Modifier.size(SmallQrSize), appearance = skeletonAppearance) {
                SkeletonBlock(modifier = Modifier.size(SmallQrSize))
            }
        } else {
            ItdamQrCode(content = url, description = SHARE_QR_DESCRIPTION, modifier = Modifier.size(SmallQrSize))
        }
        Column(
            modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
            verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xs),
        ) {
            TextWithArrow(text = ENLARGE_TITLE, style = ItdamTheme.typography.semiBold16, arrowSize = TitleArrowSize)
            PhraseBreakText(text = SHARE_QR_GUIDE, style = ItdamTheme.typography.medium14, color = ItdamTheme.colors.textTertiary)
            TextWithArrow(
                text = SHARING_SETTINGS_TEXT,
                style = ItdamTheme.typography.medium14,
                arrowSize = LinkArrowSize,
                modifier =
                    Modifier.contentPressClickable(
                        onClick = onOpenSharingSettings,
                        touchPadding = PaddingValues(vertical = ItdamTheme.spacing.xs),
                    ),
            )
        }
    }
}

/** 글 바로 뒤에 › 화살표 */
@Composable
private fun TextWithArrow(
    text: String,
    style: TextStyle,
    arrowSize: Dp,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = text,
            style = style,
            color = ItdamTheme.colors.textPrimary,
            modifier = Modifier.weight(FILL_REMAINING_WEIGHT, fill = false),
        )
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = ItdamTheme.colors.iconDefault,
            modifier = Modifier.size(arrowSize),
        )
    }
}

/**
 * QR 크게 보기, 펼쳐진 시트 위에 전체 화면으로 겹치고 [뒤로]로 닫으면 시트에 머묾 (High fi 건강 상세 레포트)
 * 시트에서 발급한 QR을 그대로 쓰고, 떠 있는 동안 화면 밝기를 올리고 화면 꺼짐을 막음
 */
@Composable
internal fun EnlargedQrDialog(
    uiState: QrShortcutUiState,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    onOpenSharingSettings: () -> Unit,
) {
    KeepScreenBright()
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val view = LocalView.current
        SideEffect {
            // 밝은 바탕이라 상태 표시줄 글자를 어둡게 함
            (view.parent as? DialogWindowProvider)?.window?.let { window ->
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
            }
        }
        EnlargedQrContent(uiState = uiState, onBack = onDismiss, onRetry = onRetry, onOpenSharingSettings = onOpenSharingSettings)
    }
}

@Composable
private fun EnlargedQrContent(
    uiState: QrShortcutUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenSharingSettings: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().background(ItdamTheme.colors.bgCanvas).navigationBarsPadding()) {
        ItdamTopBar(title = ENLARGED_TITLE, onBack = onBack)
        Box(modifier = Modifier.weight(FILL_REMAINING_WEIGHT).fillMaxWidth(), contentAlignment = Alignment.Center) {
            QrGuideContent(
                uiState = uiState,
                onRetry = onRetry,
                onOpenSharingSettings = onOpenSharingSettings,
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(ItdamTheme.spacing.xl),
            )
        }
    }
}

private const val ENLARGE_TITLE = "건강 상세 레포트 바로가기"
private const val ENLARGED_TITLE = "건강 상세 레포트"

/** High fi 시트 안의 QR 89 */
internal val SmallQrSize = 89.dp

/** 제목 뒤 › 크기, High fi 24 */
private val TitleArrowSize = 24.dp
private val LinkArrowSize = 16.dp

internal val PreviewIssuedQr =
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

@ComponentPreviews
@Composable
private fun HealthCardQrCardPreview() {
    ComponentPreviewSurface {
        HealthCardQrCard(uiState = PreviewIssuedQr, onEnlarge = {}, onRetry = {}, onOpenSharingSettings = {})
        HealthCardQrCard(
            uiState = QrShortcutUiState(isOpen = true, issue = ShareLinkIssue.ConsentRequired),
            onEnlarge = {},
            onRetry = {},
            onOpenSharingSettings = {},
        )
    }
}

@ComponentPreviews
@Composable
private fun EnlargedQrContentPreview() {
    ItdamTheme { EnlargedQrContent(uiState = PreviewIssuedQr, onBack = {}, onRetry = {}, onOpenSharingSettings = {}) }
}
