package com.itdam.app.feature.visit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import com.itdam.app.designsystem.component.ItdamBottomSheet
import com.itdam.app.designsystem.component.ItdamChip
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.rule.VisitPeriod

/** 03-01 기간 선택 시트, 칩을 누르면 바로 목록에 적용하고 닫힘 (High fi 기간 선택 칩) */
@Composable
internal fun VisitPeriodSheet(
    selected: VisitPeriod,
    onSelect: (VisitPeriod) -> Unit,
    onDismiss: () -> Unit,
) {
    ItdamBottomSheet(onDismiss = onDismiss, title = TITLE) {
        PeriodChips(selected = selected, onSelect = onSelect)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PeriodChips(
    selected: VisitPeriod,
    onSelect: (VisitPeriod) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
    ) {
        VisitPeriod.entries.forEach { period ->
            ItdamChip(
                text = period.sheetLabel,
                selected = period == selected,
                role = Role.RadioButton,
                onClick = { onSelect(period) },
            )
        }
    }
}

/** 시트 칩 글자, 화면정의서 03-01 기간 선택지 */
private val VisitPeriod.sheetLabel: String
    get() =
        when (this) {
            VisitPeriod.ALL -> "전체"
            VisitPeriod.THIS_MONTH -> "이번 달"
            VisitPeriod.THIS_WEEK -> "이번 주"
            VisitPeriod.THIS_YEAR -> "올해"
            VisitPeriod.TODAY -> "오늘"
        }

/** 목록 위 기간 칩 글자, 전체면 "기간"이고 그 밖에는 고른 기간 이름 (화면정의서 03-01 5번) */
internal val VisitPeriod.chipLabel: String
    get() = if (this == VisitPeriod.ALL) PERIOD_CHIP_DEFAULT else sheetLabel

private const val TITLE = "기간 선택"
private const val PERIOD_CHIP_DEFAULT = "기간"

private const val LARGE_FONT_SCALE = 2f

@Composable
private fun PeriodPreviewContent() {
    ItdamTheme {
        Box(modifier = Modifier.background(ItdamTheme.colors.bgSurface)) {
            PeriodChips(selected = VisitPeriod.ALL, onSelect = {})
        }
    }
}

@Preview
@Composable
private fun VisitPeriodSheetPreview() {
    PeriodPreviewContent()
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun VisitPeriodSheetLargeFontPreview() {
    PeriodPreviewContent()
}
