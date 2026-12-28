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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.itdam.app.R
import com.itdam.app.designsystem.theme.ItdamPalette
import com.itdam.app.designsystem.theme.ItdamTheme

/**
 * 이름표가 위에 붙은 입력 상자 (High fi Text Input 기준)
 * 옅은 회색 바탕에 테두리를 두고, 쓰는 중에는 테두리를 border/brand로 바꿈 (피그마에 값 없음)
 * 값이 있으면 오른쪽에 지우기 × 버튼을 표시하고, 누르면 값을 비움
 * [clearVisible] · [onClear]로 지우기 버튼을 보일 때와 누를 때의 동작을 바꿀 수 있음 (예: 03-05 칸 지우기)
 * [trailing]은 지우기 버튼 뒤, 상자 오른쪽 끝에 붙는 글자나 아이콘
 * [focusRequester]를 주면 밖에서 이 칸에 입력 커서를 둘 수 있음
 * [minLines]는 여러 줄을 적는 칸의 처음 줄 수, 더 적으면 늘어남
 * [spokenLabel]은 이름표를 그리지 않는 칸의 이름, TalkBack이 칸의 글 앞에 읽음
 * [enabled]가 거짓이면 회색 바탕 · 흐린 글자로 바꾸고 입력을 막음 (피그마에 값 없음)
 */
@Composable
internal fun ItdamTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    trailing: (@Composable () -> Unit)? = null,
    clearVisible: Boolean = value.isNotEmpty(),
    onClear: () -> Unit = { onValueChange("") },
    focusRequester: FocusRequester? = null,
    spokenLabel: String? = null,
) {
    val colors = ItdamTheme.colors
    val typography = ItdamTheme.typography
    val shape = RoundedCornerShape(ItdamTheme.radius.sm)
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    // 글자만 넘기면 받지 않은 글자 수만큼 커서가 밀려, 커서 위치까지 들고 있음
    var fieldValue by remember { mutableStateOf(TextFieldValue(value)) }
    val shownValue = fieldValue.withAcceptedText(value)
    SideEffect { if (fieldValue != shownValue) fieldValue = shownValue }
    // 다시 그려지기 전에 이어진 입력도 빠뜨리지 않도록 마지막으로 알린 글과 비교
    var lastText by remember(value) { mutableStateOf(value) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
    ) {
        label?.let { Text(text = it, style = typography.medium14, color = colors.textTertiary) }
        BasicTextField(
            value = shownValue,
            onValueChange = {
                fieldValue = it
                val isTextChanged = lastText != it.text
                lastText = it.text
                if (isTextChanged) onValueChange(it.text)
            },
            singleLine = singleLine,
            minLines = minLines,
            enabled = enabled,
            keyboardOptions = keyboardOptions,
            textStyle = typography.medium16.copy(color = if (enabled) colors.textPrimary else colors.textDisabled),
            cursorBrush = SolidColor(colors.borderBrand),
            interactionSource = interactionSource,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .then(focusRequester?.let { Modifier.focusRequester(it) } ?: Modifier)
                    .then(
                        spokenLabel?.let { label ->
                            val written = value.ifEmpty { placeholder.orEmpty() }
                            Modifier.semantics { contentDescription = "$label$SPOKEN_LABEL_SEPARATOR$written" }
                        } ?: Modifier,
                    ),
            decorationBox = { innerTextField ->
                Row(
                    modifier =
                        Modifier
                            .heightIn(min = MinTouchSize)
                            // High fi 바탕 #F4F5F8은 화면 바탕과 같은 gray100이라 bg/canvas를 씀
                            .background(if (enabled) colors.bgCanvas else colors.bgSurfaceSubtle, shape)
                            .border(BorderWidth, borderColor(enabled = enabled, isFocused = isFocused), shape)
                            // High fi 위아래 12 · 좌우 15를 md · lg로 맞춤
                            .padding(horizontal = ItdamTheme.spacing.lg, vertical = ItdamTheme.spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
                ) {
                    Box(modifier = Modifier.weight(FILL_REMAINING_WEIGHT)) {
                        if (value.isEmpty() && placeholder != null) {
                            Text(
                                text = placeholder,
                                style = typography.medium16,
                                color = colors.textDisabled,
                            )
                        }
                        innerTextField()
                    }
                    if (enabled && clearVisible) {
                        ClearButton(onClick = onClear)
                    }
                    trailing?.invoke()
                }
            },
        )
    }
}

/**
 * 화면이 받아들인 글 [text]로 맞춘 값, 입력한 글을 그대로 받았으면 바꾸지 않음
 * 받지 않은 글자는 커서 바로 앞에 있으므로, 커서 뒤에 남은 글자 수를 지켜 커서를 입력한 자리에 둠
 */
internal fun TextFieldValue.withAcceptedText(text: String): TextFieldValue {
    if (this.text == text) return this
    val lengthAfterCursor = this.text.length - selection.end
    return TextFieldValue(text = text, selection = TextRange((text.length - lengthAfterCursor).coerceIn(0, text.length)))
}

/** 입력 칸의 지우기 × 버튼, 옅은 회색 원 안에 진회색 × 표시 */
@Composable
private fun ClearButton(onClick: () -> Unit) {
    // 보이는 칸은 아이콘 크기로 두어 입력 칸 높이를 High fi 48에 맞추고,
    // 누르는 영역은 Compose가 터치를 최소 48dp까지 넓혀 받는 동작에 맡김
    Box(
        modifier =
            Modifier
                .size(ClearTouchBoxSize)
                .iconPressClickable(onClick = onClick)
                .semantics { contentDescription = CLEAR_DESCRIPTION },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.size(ClearCircleSize).background(ClearCircleColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_close),
                contentDescription = null,
                tint = ClearGlyphColor,
                modifier = Modifier.size(ClearGlyphSize),
            )
        }
    }
}

/** TalkBack이 칸 이름과 적은 글 사이에서 잠깐 쉬도록 넣는 구분 */
private const val SPOKEN_LABEL_SEPARATOR = ", "

/** 지우기 버튼을 TalkBack이 읽는 이름 */
private const val CLEAR_DESCRIPTION = "지우기"

/** 지우기 버튼의 보이는 칸, 아이콘 기본 크기 */
private val ClearTouchBoxSize = 24.dp

/** 지우기 원 크기, High fi 15를 16으로 맞춤 */
private val ClearCircleSize = 16.dp

/** 원 안 × 아이콘 크기, Material close 아이콘의 × 획이 High fi처럼 6쯤 되는 크기 */
private val ClearGlyphSize = 10.dp

// High fi #DBDBDB · #585858에 가장 가까운 원색, 맞는 색 역할이 없어 원색을 씀
private val ClearCircleColor = ItdamPalette.gray300
private val ClearGlyphColor = ItdamPalette.gray700

@Composable
private fun borderColor(
    enabled: Boolean,
    isFocused: Boolean,
) = when {
    isFocused && enabled -> ItdamTheme.colors.borderBrand
    else -> ItdamTheme.colors.borderDefault
}

private const val PREVIEW_LABEL = "이름"
private const val PREVIEW_PLACEHOLDER = "이름"
private const val PREVIEW_VALUE = "홍길동"
private const val PREVIEW_UNIT_LABEL = "키"
private const val PREVIEW_UNIT_PLACEHOLDER = "키"
private const val PREVIEW_UNIT = "cm"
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
            label = PREVIEW_UNIT_LABEL,
            placeholder = PREVIEW_UNIT_PLACEHOLDER,
            trailing = {
                Text(text = PREVIEW_UNIT, style = ItdamTheme.typography.medium16, color = ItdamTheme.colors.textTertiary)
            },
        )
        ItdamTextField(value = PREVIEW_MEMO_VALUE, onValueChange = {}, label = PREVIEW_MEMO_LABEL, singleLine = false)
    }
}
