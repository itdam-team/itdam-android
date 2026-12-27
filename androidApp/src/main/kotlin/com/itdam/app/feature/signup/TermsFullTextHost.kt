package com.itdam.app.feature.signup

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.net.toUri
import com.itdam.app.designsystem.component.ItdamBottomSheet
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamSkeleton
import com.itdam.app.designsystem.component.LOAD_ERROR_TEXT
import com.itdam.app.designsystem.component.SkeletonParagraph
import com.itdam.app.designsystem.component.showToast
import com.itdam.app.designsystem.theme.ItdamTheme
import kotlinx.coroutines.launch

/**
 * 약관 · 방침 전문 표시, 전문 페이지는 앱 위에 시트처럼 올라오는 브라우저로 엶
 * 문서를 기다리는 동안과 불러오지 못했을 때, 전문 주소가 아직 없을 때는 앱의 시트로 알려 줌
 * 페이지를 열 브라우저가 없으면 [toastHostState]에 토스트 표시
 */
@Composable
internal fun TermsFullTextHost(
    viewModel: TermsFullTextViewModel,
    toastHostState: SnackbarHostState,
) {
    val sheet by viewModel.sheet.collectAsState()
    val scope = rememberCoroutineScope()
    val activity = LocalActivity.current
    val pageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { viewModel.onPageClosed() }
    val pageIntent = rememberPageIntent()

    LaunchedEffect(viewModel, toastHostState, pageIntent) {
        viewModel.events.collect { event ->
            when (event) {
                is TermsFullTextEvent.OpenPage -> {
                    val isOpened = pageLauncher.tryLaunch(Intent(pageIntent).setData(event.url.toUri()))
                    if (!isOpened) {
                        viewModel.onPageClosed()
                        scope.launch { toastHostState.showToast(LOAD_ERROR_TEXT) }
                    }
                }
            }
        }
    }
    // 다른 화면으로 떠나면 닫음, 화면을 돌려 다시 만들어지는 동안은 그대로 둠
    DisposableEffect(viewModel, activity) {
        onDispose { if (activity?.isChangingConfigurations != true) viewModel.close() }
    }

    sheet?.let { opened ->
        ItdamBottomSheet(onDismiss = viewModel::close, title = opened.title) {
            TermsFullTextContent(content = opened.content, onRetry = viewModel::retry)
        }
    }
}

/** 시트처럼 올라오는 브라우저를 여는 Intent, 이 모양을 지원하지 않는 브라우저는 전체 화면으로 열림 */
@Composable
private fun rememberPageIntent(): Intent {
    val windowHeight = LocalWindowInfo.current.containerSize.height
    val cornerRadius = ItdamTheme.radius.md
    return remember(windowHeight, cornerRadius) {
        CustomTabsIntent
            .Builder()
            .setInitialActivityHeightPx((windowHeight * PAGE_HEIGHT_FRACTION).toInt())
            .setToolbarCornerRadiusDp(cornerRadius.value.toInt())
            // 앱은 라이트 테마만 씀
            .setColorScheme(CustomTabsIntent.COLOR_SCHEME_LIGHT)
            .build()
            .intent
    }
}

private fun ActivityResultLauncher<Intent>.tryLaunch(intent: Intent): Boolean =
    try {
        launch(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }

// 시트 안쪽 내용, Preview에서도 시트 창 없이 그려 보려고 따로 둠
@Composable
private fun TermsFullTextContent(
    content: TermsFullTextSheet.Content,
    onRetry: () -> Unit,
) {
    when (content) {
        TermsFullTextSheet.Content.LOADING -> {
            ItdamSkeleton { SkeletonParagraph(lineCount = SKELETON_LINE_COUNT) }
        }

        TermsFullTextSheet.Content.LOAD_FAILED -> {
            ItdamLoadError(onRetry = onRetry, modifier = Modifier.fillMaxWidth())
        }

        TermsFullTextSheet.Content.PREPARING -> {
            Text(text = FULL_TEXT_PLACEHOLDER, style = ItdamTheme.typography.regular16, color = ItdamTheme.colors.textPrimary)
        }
    }
}

// 임시 - 약관 전문 나오면 교체
private const val FULL_TEXT_PLACEHOLDER = "전문은 준비 중이에요"

/** 전문 페이지 시트의 처음 높이, 건강 카드 시트의 최대 높이와 같은 비율이고 끌어서 전체 화면까지 늘릴 수 있음 */
private const val PAGE_HEIGHT_FRACTION = 0.844f

/** 문서를 기다리는 동안 보여 주는 글 줄 수 */
private const val SKELETON_LINE_COUNT = 5

private const val LARGE_FONT_SCALE = 2f

@Composable
private fun TermsFullTextPreviewContent() {
    ItdamTheme {
        Column(
            modifier = Modifier.background(ItdamTheme.colors.bgSurface).padding(ItdamTheme.spacing.xl),
            verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xl),
        ) {
            TermsFullTextSheet.Content.entries.forEach { content -> TermsFullTextContent(content = content, onRetry = {}) }
        }
    }
}

@Preview
@Composable
private fun TermsFullTextPreview() {
    TermsFullTextPreviewContent()
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun TermsFullTextLargeFontPreview() {
    TermsFullTextPreviewContent()
}
