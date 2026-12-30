package com.itdam.app.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.itdam.app.designsystem.theme.ItdamTheme

/** 내용을 불러오지 못했을 때의 공통 문구 */
internal const val LOAD_ERROR_TEXT = "내용을 불러오지 못했어요"
private const val RETRY_TEXT = "다시 시도"

/**
 * 불러오기 실패 표시, 화면정의서 공통 규칙의 문구와 [다시 시도] 버튼을 가운데에 표시
 * [modifier]로 높이를 넓히면 남은 자리의 세로 가운데에 둠
 * 문구는 text/secondary, 버튼은 Secondary (피그마에 값 없음)
 */
@Composable
internal fun ItdamLoadError(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg, Alignment.CenterVertically),
    ) {
        Text(
            text = LOAD_ERROR_TEXT,
            style = ItdamTheme.typography.regular16,
            color = ItdamTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        ItdamButton(text = RETRY_TEXT, onClick = onRetry, type = ItdamButtonType.Secondary)
    }
}

@ComponentPreviews
@Composable
private fun ItdamLoadErrorPreview() {
    ComponentPreviewSurface {
        ItdamLoadError(onRetry = {}, modifier = Modifier.fillMaxWidth())
    }
}
