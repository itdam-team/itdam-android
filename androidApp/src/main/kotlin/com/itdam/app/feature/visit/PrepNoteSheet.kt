package com.itdam.app.feature.visit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.component.ItdamBottomSheet
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.component.ItdamTextField
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.rule.VisitScheduleLimits
import com.itdam.app.domain.rule.limitedInput

/**
 * 03-02 준비할 것을 적는 시트 (High fi 준비사항 메모 시트)
 * [추가하기]로 적은 글을 칸에 넣고, [닫기]나 바깥을 누르면 칸은 그대로
 */
@Composable
internal fun PrepNoteSheet(
    prepNote: String,
    onApply: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    ItdamBottomSheet(onDismiss = onDismiss, title = TITLE) {
        PrepNoteContent(prepNote = prepNote, onApply = onApply)
    }
}

// 시트 안쪽 내용, Preview에서도 시트 창 없이 그려 보려고 따로 둠
@Composable
private fun PrepNoteContent(
    prepNote: String,
    onApply: (String) -> Unit,
) {
    var draft by rememberSaveable { mutableStateOf(prepNote) }

    // 글자가 커지면 내용이 시트보다 길어져 시트 안을 스크롤
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        // High fi 칸과 버튼 사이 29를 xl + sm으로 맞춤
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xl + ItdamTheme.spacing.sm),
    ) {
        ItdamTextField(
            value = draft,
            onValueChange = { draft = limitedInput(draft, it, VisitScheduleLimits.PREP_NOTE_MAX_LENGTH) },
            placeholder = PLACEHOLDER,
            singleLine = false,
            minLines = NOTE_MIN_LINES,
            modifier = Modifier.fillMaxWidth(),
        )
        ItdamButton(text = APPLY, onClick = { onApply(draft) }, modifier = Modifier.fillMaxWidth())
    }
}

private const val TITLE = "준비할 것"
private const val PLACEHOLDER = "증상 내용 예)어지러움, 설사"
private const val APPLY = "추가하기"

/** 적는 칸의 처음 줄 수, High fi 칸 높이 220에 맞춤 */
private const val NOTE_MIN_LINES = 9

private const val LARGE_FONT_SCALE = 2f
private const val PREVIEW_NOTE = "혈압 수첩 챙기기"

@Composable
private fun PrepNotePreviewContent(prepNote: String) {
    ItdamTheme {
        Box(modifier = Modifier.background(ItdamTheme.colors.bgSurface)) {
            PrepNoteContent(prepNote = prepNote, onApply = {})
        }
    }
}

@Preview
@Composable
private fun PrepNoteSheetPreview() {
    PrepNotePreviewContent(prepNote = "")
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun PrepNoteSheetLargeFontPreview() {
    PrepNotePreviewContent(prepNote = PREVIEW_NOTE)
}
