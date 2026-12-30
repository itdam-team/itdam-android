package com.itdam.app.feature.signup

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.http.SslError
import android.view.MotionEvent
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/**
 * 약관 · 방침 전문 페이지를 앱 안에 표시, 페이지 안의 링크는 밖의 브라우저나 메일 앱으로 엶
 * 링크를 열 앱이 없으면 [onLinkFailed]를 부름
 */
@Composable
internal fun TermsWebView(
    url: String,
    onLoaded: () -> Unit,
    onFailed: () -> Unit,
    onLinkFailed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnLoaded by rememberUpdatedState(onLoaded)
    val currentOnFailed by rememberUpdatedState(onFailed)
    val currentOnLinkFailed by rememberUpdatedState(onLinkFailed)
    // 시트 창의 테마를 쓰면 페이지가 어두운 색으로 열려, 라이트 테마인 앱 화면의 것을 씀
    val activity = LocalActivity.current
    AndroidView(
        factory = { sheetContext ->
            val context = activity ?: sheetContext
            SheetWebView(context).apply {
                // 높이가 정해지지 않은 WebView에서는 노션이 화면 높이를 0으로 계산해 본문이 보이지 않음
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                webViewClient =
                    TermsWebViewClient(
                        onLoaded = { currentOnLoaded() },
                        onFailed = { currentOnFailed() },
                        onLink = { link -> if (!context.openOutside(link)) currentOnLinkFailed() },
                    )
                loadUrl(url)
            }
        },
        modifier = modifier,
        onRelease = WebView::destroy,
    )
}

/** 시트가 끌기를 가로채지 않아 안에서 위아래로 스크롤할 수 있는 WebView */
@SuppressLint("ViewConstructor")
private class SheetWebView(
    context: Context,
) : WebView(context) {
    init {
        // 노션 페이지는 JavaScript와 저장소가 있어야 내용을 그림
        @SuppressLint("SetJavaScriptEnabled")
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.allowFileAccess = false
        settings.allowContentAccess = false
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) parent?.requestDisallowInterceptTouchEvent(true)
        return super.onTouchEvent(event)
    }
}

/** 페이지를 불러온 결과를 알리고, 페이지 안의 링크는 [onLink]로 넘김 */
private class TermsWebViewClient(
    private val onLoaded: () -> Unit,
    private val onFailed: () -> Unit,
    private val onLink: (Uri) -> Unit,
) : WebViewClient() {
    override fun shouldOverrideUrlLoading(
        view: WebView,
        request: WebResourceRequest,
    ): Boolean {
        // 페이지 안에 끼운 화면과 처음 주소가 다른 주소로 넘어가는 것은 링크가 아님
        if (!request.isForMainFrame || (request.isRedirect && !request.hasGesture())) return false
        onLink(request.url)
        return true
    }

    override fun onPageFinished(
        view: WebView,
        url: String?,
    ) {
        view.awaitContent(checksLeft = MAX_CONTENT_CHECKS)
    }

    // 노션은 페이지를 다 받은 뒤에 본문을 그려, 본문이 나타날 때까지 기다렸다가 알림
    private fun WebView.awaitContent(checksLeft: Int) {
        if (!isAttachedToWindow) return
        evaluateJavascript(HAS_CONTENT_SCRIPT) { hasContent ->
            if (hasContent == JS_TRUE || checksLeft == 0) {
                onLoaded()
            } else {
                postDelayed({ awaitContent(checksLeft - 1) }, CONTENT_CHECK_INTERVAL_MS)
            }
        }
    }

    override fun onReceivedError(
        view: WebView,
        request: WebResourceRequest,
        error: WebResourceError,
    ) {
        if (request.isForMainFrame) onFailed()
    }

    override fun onReceivedHttpError(
        view: WebView,
        request: WebResourceRequest,
        errorResponse: WebResourceResponse,
    ) {
        if (request.isForMainFrame) onFailed()
    }

    override fun onReceivedSslError(
        view: WebView,
        handler: SslErrorHandler,
        error: SslError,
    ) {
        handler.cancel()
        onFailed()
    }

    // 처리하지 않으면 WebView가 멈췄을 때 앱까지 함께 종료됨
    override fun onRenderProcessGone(
        view: WebView,
        detail: RenderProcessGoneDetail,
    ): Boolean {
        onFailed()
        return true
    }
}

// 페이지가 다른 앱의 기능을 함부로 부르지 못하도록 웹과 메일 주소만 엶
private fun Context.openOutside(link: Uri): Boolean {
    val action =
        when (link.scheme) {
            in WEB_SCHEMES -> Intent.ACTION_VIEW
            MAIL_SCHEME -> Intent.ACTION_SENDTO
            else -> return true
        }
    return try {
        startActivity(Intent(action, link))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

/** 노션 페이지에 본문이 그려졌는지 확인하는 스크립트 */
private const val HAS_CONTENT_SCRIPT = "document.querySelector('.notion-page-content') !== null"
private const val JS_TRUE = "true"
private const val CONTENT_CHECK_INTERVAL_MS = 100L

/** 본문을 기다리는 최대 횟수, 5초가 지나면 본문을 찾지 못해도 페이지를 그대로 보여 줌 */
private const val MAX_CONTENT_CHECKS = 50

private val WEB_SCHEMES = setOf("https", "http")
private const val MAIL_SCHEME = "mailto"
