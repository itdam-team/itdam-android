package com.itdam.app.feature.signup

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamBottomSheet
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamSkeleton
import com.itdam.app.designsystem.component.LOAD_ERROR_TEXT
import com.itdam.app.designsystem.component.SkeletonParagraph
import com.itdam.app.designsystem.component.showToast
import com.itdam.app.designsystem.theme.ItdamTheme
import kotlinx.coroutines.launch

/**
 * 약관 · 방침 전문 시트, 01-01과 06-01에서 약관을 누르면 앱 위에 올라옴
 * 어느 브라우저를 쓰는 휴대폰에서도 같은 모양이도록 전문 페이지를 앱의 시트 안에 표시
 */
@Composable
internal fun TermsFullTextSheet(viewModel: TermsFullTextSheetViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val activity = LocalActivity.current
    // 다른 화면으로 떠나면 닫음, 화면을 돌려 다시 만들어지는 동안은 그대로 둠
    DisposableEffect(viewModel, activity) {
        onDispose { if (activity?.isChangingConfigurations != true) viewModel.close() }
    }

    uiState?.let { opened ->
        val toastHostState = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()
        ItdamBottomSheet(
            onDismiss = viewModel::close,
            title = opened.title,
            toastHostState = toastHostState,
            heightFraction = SHEET_HEIGHT_FRACTION,
        ) {
            Box(modifier = Modifier.weight(FILL_REMAINING_WEIGHT).fillMaxWidth()) {
                if (opened.content != TermsFullTextSheetUiState.Content.LOAD_FAILED) {
                    TermsWebView(
                        url = opened.url,
                        onLoaded = viewModel::onPageLoaded,
                        onFailed = viewModel::onPageFailed,
                        onLinkFailed = { scope.launch { toastHostState.showToast(LOAD_ERROR_TEXT) } },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                SheetStatus(content = opened.content, onRetry = viewModel::retry)
            }
        }
    }
}

// 페이지를 불러오는 중과 실패 표시, 다 불러왔으면 아무것도 그리지 않아 아래의 페이지가 보임
@Composable
private fun SheetStatus(
    content: TermsFullTextSheetUiState.Content,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (content) {
        TermsFullTextSheetUiState.Content.LOADING -> {
            ItdamSkeleton(modifier = modifier.fillMaxSize().background(ItdamTheme.colors.bgSurface)) {
                SkeletonParagraph(lineCount = SKELETON_LINE_COUNT)
            }
        }

        TermsFullTextSheetUiState.Content.LOAD_FAILED -> {
            ItdamLoadError(onRetry = onRetry, modifier = modifier.fillMaxSize())
        }

        TermsFullTextSheetUiState.Content.LOADED -> {}
    }
}

/** 시트의 높이, 불러오는 중과 다 불러온 뒤의 높이가 같도록 고정 */
private const val SHEET_HEIGHT_FRACTION = 0.844f

/** 페이지를 기다리는 동안 보여 주는 글 줄 수 */
private const val SKELETON_LINE_COUNT = 5

private const val LARGE_FONT_SCALE = 2f

@Composable
private fun TermsFullTextSheetPreviewContent() {
    ItdamTheme {
        Column(
            modifier = Modifier.background(ItdamTheme.colors.bgSurface).padding(ItdamTheme.spacing.xl),
            verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xl),
        ) {
            listOf(TermsFullTextSheetUiState.Content.LOADING, TermsFullTextSheetUiState.Content.LOAD_FAILED).forEach { content ->
                Box(modifier = Modifier.weight(FILL_REMAINING_WEIGHT)) { SheetStatus(content = content, onRetry = {}) }
            }
        }
    }
}

@Preview
@Composable
private fun TermsFullTextSheetPreview() {
    TermsFullTextSheetPreviewContent()
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun TermsFullTextSheetLargeFontPreview() {
    TermsFullTextSheetPreviewContent()
}
