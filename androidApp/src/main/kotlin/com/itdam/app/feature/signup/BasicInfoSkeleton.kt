package com.itdam.app.feature.signup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.component.ItdamSkeleton
import com.itdam.app.designsystem.component.SkeletonChips
import com.itdam.app.designsystem.component.SkeletonField
import com.itdam.app.designsystem.component.SkeletonHeader
import com.itdam.app.designsystem.component.SkeletonText
import com.itdam.app.designsystem.theme.ItdamTheme

/** 01-03 기본 정보 입력과 06-02 정보수정을 불러오는 동안 두는 뼈대, [BasicInfoFields]와 같은 배치 */
@Composable
internal fun BasicInfoSkeleton(modifier: Modifier = Modifier) {
    ItdamSkeleton(
        modifier = modifier,
        contentPadding = PaddingValues(ItdamTheme.spacing.xl),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xl),
    ) {
        SkeletonHeader(hasGuide = false)
        repeat(FIELD_COUNT) { SkeletonField() }
        LabeledChipRows(rows = listOf(GenderChipWidths))
        LabeledChipRows(rows = listOf(RhChipWidths, AboChipWidths))
    }
}

/** 이름표와 칩 줄 자리 */
@Composable
private fun LabeledChipRows(rows: List<List<Dp>>) {
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm)) {
        SkeletonText(style = ItdamTheme.typography.medium14, modifier = Modifier.width(LabelWidth))
        rows.forEach { widths -> SkeletonChips(widths = widths) }
    }
}

/** 이름과 생년월일 */
private const val FIELD_COUNT = 2
private val LabelWidth = 40.dp
private val GenderChipWidths = listOf(48.dp, 48.dp)
private val RhChipWidths = listOf(60.dp, 60.dp)
private val AboChipWidths = listOf(56.dp, 56.dp, 56.dp, 64.dp)

private const val LARGE_FONT_SCALE = 2f

@Composable
private fun BasicInfoSkeletonPreviewContent() {
    ItdamTheme {
        Column(modifier = Modifier.background(ItdamTheme.colors.bgSurface)) { BasicInfoSkeleton() }
    }
}

@Preview
@Composable
private fun BasicInfoSkeletonPreview() {
    BasicInfoSkeletonPreviewContent()
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun BasicInfoSkeletonLargeFontPreview() {
    BasicInfoSkeletonPreviewContent()
}
