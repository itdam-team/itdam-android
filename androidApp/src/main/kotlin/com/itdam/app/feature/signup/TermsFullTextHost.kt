package com.itdam.app.feature.signup

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.itdam.app.designsystem.component.LOAD_ERROR_TEXT
import com.itdam.app.designsystem.component.showToast
import kotlinx.coroutines.launch

/**
 * 01-02 약관 · 방침 전문 표시, 이미 동의 시트가 떠 있어 시트를 겹치지 않고 전체 화면 브라우저로 엶
 * 페이지를 열 브라우저가 없으면 [toastHostState]에 토스트 표시
 */
@Composable
internal fun TermsFullTextHost(
    viewModel: TermsFullTextViewModel,
    toastHostState: SnackbarHostState,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val pageIntent = remember { pageIntent() }

    // 브라우저를 닫지 않고 최소화해도 돌아온 것으로 보고 다른 문서를 열 수 있게 함
    LifecycleResumeEffect(viewModel) {
        viewModel.onPageClosed()
        onPauseOrDispose {}
    }
    LaunchedEffect(viewModel, toastHostState, context, pageIntent) {
        viewModel.events.collect { event ->
            when (event) {
                is TermsFullTextEvent.OpenPage -> {
                    val isOpened = context.tryStartActivity(Intent(pageIntent).setData(event.url.toUri()))
                    if (!isOpened) {
                        viewModel.onPageClosed()
                        scope.launch { toastHostState.showToast(LOAD_ERROR_TEXT) }
                    }
                }
            }
        }
    }
}

/** 앱으로 바로 돌아올 수 있는 전체 화면 브라우저를 여는 Intent */
private fun pageIntent(): Intent =
    CustomTabsIntent
        .Builder()
        // 앱은 라이트 테마만 씀
        .setColorScheme(CustomTabsIntent.COLOR_SCHEME_LIGHT)
        .build()
        .intent

private fun Context.tryStartActivity(intent: Intent): Boolean =
    try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
