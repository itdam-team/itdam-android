package com.itdam.app.feature.signup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.component.ItdamBottomSheet
import com.itdam.app.designsystem.theme.ItdamTheme

/** 약관 · 방침 전문 시트, 01-01 약관 링크와 01-02 동의 줄 화살표에서 열고 제목은 [term]의 이름 */
@Composable
internal fun TermsFullTextSheet(
    term: ConsentTerm,
    onDismiss: () -> Unit,
) {
    ItdamBottomSheet(onDismiss = onDismiss, title = term.label) {
        TermsFullTextContent()
    }
}

// 시트 안쪽 내용, Preview에서도 시트 창 없이 그려 보려고 따로 둠
@Composable
private fun TermsFullTextContent() {
    Text(text = FULL_TEXT_PLACEHOLDER, style = ItdamTheme.typography.regular16, color = ItdamTheme.colors.textPrimary)
}

// 임시 - 약관 전문 나오면 교체 (2026-12-14 사용자 결정)
private const val FULL_TEXT_PLACEHOLDER = "전문은 준비 중이에요"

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
