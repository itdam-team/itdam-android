package com.itdam.app.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.itdam.app.R
import com.itdam.app.designsystem.theme.ItdamTheme

/** + 아이콘 크기, High fi 20 */
private val AddIconSize = 20.dp

/** 추가 버튼 바탕색 종류 */
internal enum class ItdamAddButtonColor {
    /** bg/brand 파랑, 01 문진 기록 답 */
    Brand,

    /** bg/inverse 검정, 03-05 커닝페이퍼 */
    Inverse,
}

/**
 * + 아이콘과 글자를 둔 작은 추가 버튼 (예: + 추가하기), 입력 칸 오른쪽 아래에 둠 (High fi 기준)
 * [enabled]가 참이면 [color] 바탕, 아니면 옅은 회색 바탕에 회색 글자로 표시하고 누를 수 없음
 * 높이는 High fi 44 대신 누르는 부품 최소 높이 [MinTouchSize]
 */
@Composable
internal fun ItdamAddButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: ItdamAddButtonColor = ItdamAddButtonColor.Brand,
) {
    val colors = ItdamTheme.colors
    val shape = RoundedCornerShape(ItdamTheme.radius.md)
    val contentColor = if (enabled) colors.textOnColor else colors.textTertiary

    Row(
        modifier =
            modifier
                .heightIn(min = MinTouchSize)
                .pressColorClickable(
                    shape = shape,
                    color = if (enabled) color.background() else colors.bgCanvas,
                    pressedColor = color.pressedBackground(),
                    onClick = onClick,
                    enabled = enabled,
                ).padding(horizontal = ItdamTheme.spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        // High fi 아이콘과 글자 사이 6을 sm으로 맞춤
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_add),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(AddIconSize),
        )
        Text(text = text, style = ItdamTheme.typography.semiBold14, color = contentColor)
    }
}

@Composable
private fun ItdamAddButtonColor.background(): Color =
    when (this) {
        ItdamAddButtonColor.Brand -> ItdamTheme.colors.bgBrand
        ItdamAddButtonColor.Inverse -> ItdamTheme.colors.bgInverse
    }

@Composable
private fun ItdamAddButtonColor.pressedBackground(): Color =
    when (this) {
        ItdamAddButtonColor.Brand -> ItdamTheme.colors.bgBrandPressed
        ItdamAddButtonColor.Inverse -> InversePressedColor
    }

private const val PREVIEW_TEXT = "추가하기"

@ComponentPreviews
@Composable
private fun ItdamAddButtonPreview() {
    ComponentPreviewSurface {
        ItdamAddButton(text = PREVIEW_TEXT, onClick = {})
        ItdamAddButton(text = PREVIEW_TEXT, onClick = {}, color = ItdamAddButtonColor.Inverse)
        ItdamAddButton(text = PREVIEW_TEXT, onClick = {}, enabled = false)
    }
}
