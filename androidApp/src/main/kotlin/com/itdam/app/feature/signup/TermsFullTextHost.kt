package com.itdam.app.feature.signup

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.itdam.app.designsystem.component.LOAD_ERROR_TEXT
import com.itdam.app.designsystem.component.showToast
import com.itdam.app.designsystem.theme.ItdamTheme
import kotlinx.coroutines.launch

/**
 * 약관 · 방침 전문 표시, 전문 페이지는 앱 위에 시트처럼 올라오는 브라우저로 열고 주소가 아직 없으면 준비 중 시트를 엶
 * 문서를 불러오지 못했거나 페이지를 열 브라우저가 없으면 [toastHostState]에 토스트 표시
 */
@Composable
internal fun TermsFullTextHost(
    viewModel: TermsFullTextViewModel,
    toastHostState: SnackbarHostState,
) {
    val preparingTitle by viewModel.preparingTitle.collectAsState()
    val scope = rememberCoroutineScope()
    val pageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {}
    val pageIntent = rememberPageIntent()

    LaunchedEffect(viewModel, toastHostState, pageIntent) {
        viewModel.events.collect { event ->
            val isOpened =
                when (event) {
                    is TermsFullTextEvent.OpenPage -> pageLauncher.tryLaunch(Intent(pageIntent).setData(event.url.toUri()))
                    TermsFullTextEvent.LoadFailed -> false
                }
            if (!isOpened) scope.launch { toastHostState.showToast(LOAD_ERROR_TEXT) }
        }
    }

    preparingTitle?.let { title ->
        ItdamBottomSheet(onDismiss = viewModel::closePreparing, title = title) { TermsFullTextContent() }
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
private fun TermsFullTextContent() {
    Text(text = FULL_TEXT_PLACEHOLDER, style = ItdamTheme.typography.regular16, color = ItdamTheme.colors.textPrimary)
}

// 임시 - 약관 전문 나오면 교체
private const val FULL_TEXT_PLACEHOLDER = "전문은 준비 중이에요"

/** 전문 페이지 시트의 처음 높이, 건강 카드 시트의 최대 높이와 같은 비율이고 끌어서 전체 화면까지 늘릴 수 있음 */
private const val PAGE_HEIGHT_FRACTION = 0.844f

private const val LARGE_FONT_SCALE = 2f

@Composable
private fun TermsFullTextPreviewContent() {
    ItdamTheme {
        Box(modifier = Modifier.background(ItdamTheme.colors.bgSurface).padding(ItdamTheme.spacing.xl)) {
            TermsFullTextContent()
        }
    }
}

@Preview
@Composable
private fun TermsFullTextSheetPreview() {
    TermsFullTextPreviewContent()
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun TermsFullTextSheetLargeFontPreview() {
    TermsFullTextPreviewContent()
}
