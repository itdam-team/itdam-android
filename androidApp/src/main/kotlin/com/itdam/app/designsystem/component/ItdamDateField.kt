package com.itdam.app.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.itdam.app.R
import com.itdam.app.designsystem.theme.ItdamTheme

/** TalkBack이 이름표와 고른 날짜 사이에서 잠깐 쉬도록 넣는 구분 */
private const val DESCRIPTION_SEPARATOR = ", "

/** 달력 아이콘 크기, High fi 24 */
private val CalendarIconSize = 24.dp

/**
 * 눌러서 날짜를 고르는 날짜 칸, 입력 칸과 같은 모양에 오른쪽 달력 아이콘 표시 (High fi 날짜 Input 기준)
 * 시각처럼 아래에 고르는 칩을 펼치는 칸은 [icon]을 아래 화살표로 바꿔 씀 (High fi 03-02 방문 시간)
 * 글자를 직접 받지 않고 [onClick]으로 고르는 창을 열며, 고르는 방법(달력 · 연도 목록)은 쓰는 화면이 정함
 * [value]가 없거나 빈 글자면 [placeholder]를 흐린 글자로 표시
 * [spokenLabel]은 이름표를 그리지 않는 칸에서 TalkBack만 읽는 이름
 * TalkBack은 이름표와 칸을 한 번에 읽고 안내 글은 읽지 않음, 이름표가 없는 빈 칸만 안내 글을 읽음
 */
@Composable
internal fun ItdamDateField(
    value: String?,
    placeholder: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
    icon: ItdamPickerIcon = ItdamPickerIcon.Calendar,
    spokenLabel: String? = label,
) {
    val colors = ItdamTheme.colors
    val typography = ItdamTheme.typography
    val shape = RoundedCornerShape(ItdamTheme.radius.sm)
    val chosen = value?.takeIf { it.isNotEmpty() }
    val description = listOfNotNull(spokenLabel, chosen).joinToString(DESCRIPTION_SEPARATOR).ifEmpty { placeholder }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
    ) {
        label?.let {
            Text(
                text = it,
                style = typography.medium14,
                color = colors.textTertiary,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = MinTouchSize)
                    .clip(shape)
                    .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                    .semantics { contentDescription = description }
                    .background(if (enabled) colors.bgCanvas else colors.bgSurfaceSubtle, shape)
                    .border(BorderWidth, colors.borderDefault, shape)
                    .padding(horizontal = ItdamTheme.spacing.lg, vertical = ItdamTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        ) {
            Text(
                text = chosen ?: placeholder,
                style = typography.medium16,
                color = if (chosen != null && enabled) colors.textPrimary else colors.textDisabled,
                modifier = Modifier.weight(FILL_REMAINING_WEIGHT).clearAndSetSemantics {},
            )
            Icon(
                painter = painterResource(icon.drawableRes),
                contentDescription = null,
                tint =
                    when {
                        !enabled -> colors.textDisabled
                        icon == ItdamPickerIcon.Calendar -> colors.iconSecondary
                        else -> colors.iconDefault
                    },
                modifier = Modifier.size(CalendarIconSize),
            )
        }
    }
}

/** 고르는 칸 오른쪽 아이콘, 달력(High fi 회색)과 아래 화살표(High fi 검정) */
internal enum class ItdamPickerIcon(
    @param:DrawableRes val drawableRes: Int,
) {
    Calendar(R.drawable.ic_calendar),
    Dropdown(R.drawable.ic_expand),
}

private const val PREVIEW_LABEL = "진단 시기"
private const val PREVIEW_PLACEHOLDER = "YY.MM.DD"
private const val PREVIEW_VALUE = "24.01.01"
private const val PREVIEW_TIME_PLACEHOLDER = "00:00"

@ComponentPreviews
@Composable
private fun ItdamDateFieldPreview() {
    ComponentPreviewSurface {
        ItdamDateField(value = null, placeholder = PREVIEW_PLACEHOLDER, onClick = {}, label = PREVIEW_LABEL)
        ItdamDateField(value = PREVIEW_VALUE, placeholder = PREVIEW_PLACEHOLDER, onClick = {})
        ItdamDateField(value = null, placeholder = PREVIEW_PLACEHOLDER, onClick = {}, enabled = false)
        ItdamDateField(value = null, placeholder = PREVIEW_TIME_PLACEHOLDER, onClick = {}, icon = ItdamPickerIcon.Dropdown)
    }
}
