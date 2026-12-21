package com.itdam.app.feature.visit

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.component.ItdamBottomButton
import com.itdam.app.designsystem.component.ItdamTopBar
import com.itdam.app.designsystem.theme.ItdamTheme

/**
 * 03-10 완료, 03-09 진료 요약을 저장한 뒤의 화면
 * [홈으로]와 머리글 뒤로, 시스템 뒤로 가기 모두 03-09로 돌아가지 않고 [onGoHome]으로 홈
 */
@Composable
internal fun VisitDoneScreen(
    onGoHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onGoHome)
    Scaffold(
        modifier = modifier,
        containerColor = ItdamTheme.colors.bgSurface,
        // High fi 머리글은 뒤로 버튼만 있고 제목 없음
        topBar = { ItdamTopBar(title = "", onBack = onGoHome) },
        bottomBar = { ItdamBottomButton(text = VISIT_DONE_GO_HOME, onClick = onGoHome) },
    ) { innerPadding ->
        VisitDoneContent(
            bubbleText = BUBBLE_TEXT,
            title = DONE_TITLE,
            guide = DONE_GUIDE,
            modifier = Modifier.padding(innerPadding).fillMaxSize(),
        )
    }
}

private const val BUBBLE_TEXT = "열심히 기록 중"
private const val DONE_TITLE = "진료가 완료되었어요"
private const val DONE_GUIDE = "진료 기록은 잇담이 정리해둘게요."

private const val LARGE_FONT_SCALE = 2f

@Preview
@Composable
private fun VisitDoneScreenPreview() {
    ItdamTheme { VisitDoneScreen(onGoHome = {}) }
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun VisitDoneScreenLargeFontPreview() {
    ItdamTheme { VisitDoneScreen(onGoHome = {}) }
}
