package com.itdam.app.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import com.itdam.app.designsystem.theme.ItdamTheme

/**
 * 이름표가 위에 붙은 테두리 입력 상자
 * 쓰는 중에는 테두리를 border/brand로 바꿈 (피그마에 값 없음, 2026-12-13 사용자 결정)
 * [trailing]은 상자 오른쪽 끝에 붙는 글자나 아이콘 (예: 달력 ∨)
 * [enabled]가 거짓이면 회색 바탕 · 흐린 글자로 바꾸고 입력을 막음 (피그마에 값 없음, 2026-12-14 사용자 결정)
 */
@Composable
internal fun ItdamTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    singleLine: Boolean = true,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = ItdamTheme.colors
    val typography = ItdamTheme.typography
    val shape = RoundedCornerShape(ItdamTheme.radius.xs)
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
    ) {
        label?.let { Text(text = it, style = typography.semiBold14, color = colors.textPrimary) }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            enabled = enabled,
            keyboardOptions = keyboardOptions,
            textStyle = typography.regular16.copy(color = if (enabled) colors.textPrimary else colors.textDisabled),
            cursorBrush = SolidColor(colors.borderBrand),
            interactionSource = interactionSource,
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { innerTextField ->
                Row(
                    modifier =
                        Modifier
                            .heightIn(min = MinTouchSize)
                            .background(if (enabled) colors.bgSurface else colors.bgSurfaceSubtle, shape)
                            .border(BorderWidth, borderColor(enabled = enabled, isFocused = isFocused), shape)
                            // 여러 줄일 때 글자가 위아래 테두리에 붙지 않도록 위아래도 md (피그마에 값 없음, 2026-12-14 사용자 결정)
                            .padding(ItdamTheme.spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
                ) {
                    Box(modifier = Modifier.weight(FILL_REMAINING_WEIGHT)) {
                        if (value.isEmpty() && placeholder != null) {
                            Text(
                                text = placeholder,
                                style = typography.regular16,
                                color = if (enabled) colors.textTertiary else colors.textDisabled,
                            )
                        }
                        innerTextField()
                    }
                    trailing?.invoke()
                }
            },
        )
    }
}

@Composable
private fun borderColor(
    enabled: Boolean,
    isFocused: Boolean,
) = when {
    !enabled -> ItdamTheme.colors.borderDefault
    isFocused -> ItdamTheme.colors.borderBrand
    else -> ItdamTheme.colors.borderStrong
}

private const val PREVIEW_LABEL = "이름"
private const val PREVIEW_PLACEHOLDER = "이름"
private const val PREVIEW_VALUE = "홍길동"
private const val PREVIEW_DATE_LABEL = "생년월일"
private const val PREVIEW_DATE_PLACEHOLDER = "날짜를 골라 주세요"
private const val PREVIEW_TRAILING = "달력 ∨"
private const val PREVIEW_MEMO_LABEL = "메모"
private const val PREVIEW_MEMO_VALUE = "약 먹고 머리 아팠음\n저녁에는 괜찮아짐"

@ComponentPreviews
@Composable
private fun ItdamTextFieldPreview() {
    ComponentPreviewSurface {
        ItdamTextField(value = "", onValueChange = {}, label = PREVIEW_LABEL, placeholder = PREVIEW_PLACEHOLDER)
        ItdamTextField(value = PREVIEW_VALUE, onValueChange = {}, label = PREVIEW_LABEL)
        ItdamTextField(value = "", onValueChange = {}, label = PREVIEW_LABEL, placeholder = PREVIEW_PLACEHOLDER, enabled = false)
        ItdamTextField(
            value = "",
            onValueChange = {},
            label = PREVIEW_DATE_LABEL,
            placeholder = PREVIEW_DATE_PLACEHOLDER,
            trailing = {
                Text(text = PREVIEW_TRAILING, style = ItdamTheme.typography.regular14, color = ItdamTheme.colors.textSecondary)
            },
        )
        ItdamTextField(value = PREVIEW_MEMO_VALUE, onValueChange = {}, label = PREVIEW_MEMO_LABEL, singleLine = false)
    }
}
