package com.itdam.app.feature.medication

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.component.ItdamBottomButton
import com.itdam.app.designsystem.component.ItdamTopBar
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.feature.visit.VisitDoneContent

/**
 * 04-07 등록 완료, 약 등록을 마친 뒤 들어온 곳으로 돌아감
 * [returnsHome]이면 버튼이 [홈으로], 04-01 · 04-02 · 03-09에서 들어왔으면 [확인]
 * [뒤로]도 버튼과 같은 곳으로 [onFinish]
 */
@Composable
internal fun MedicationRegisterDoneScreen(
    returnsHome: Boolean,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = ItdamTheme.colors.bgSurface,
        topBar = { ItdamTopBar(title = TITLE, onBack = onFinish) },
        bottomBar = { ItdamBottomButton(text = if (returnsHome) GO_HOME else CONFIRM, onClick = onFinish) },
    ) { innerPadding ->
        VisitDoneContent(bubbleText = null, title = DONE_TITLE, guide = DONE_GUIDE, modifier = Modifier.padding(innerPadding).fillMaxSize())
    }
}

private const val TITLE = "약 등록"
private const val DONE_TITLE = "약 등록 완료!"
private const val DONE_GUIDE = "잇담 코치와 약 복용을 매일 체크해봐요"
private const val GO_HOME = "홈으로"
private const val CONFIRM = "확인"
private const val LARGE_FONT_SCALE = 2f

@Preview
@Composable
private fun MedicationRegisterDoneScreenPreview() {
    ItdamTheme { MedicationRegisterDoneScreen(returnsHome = true, onFinish = {}) }
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun MedicationRegisterDoneScreenLargeFontPreview() {
    ItdamTheme { MedicationRegisterDoneScreen(returnsHome = false, onFinish = {}) }
}
