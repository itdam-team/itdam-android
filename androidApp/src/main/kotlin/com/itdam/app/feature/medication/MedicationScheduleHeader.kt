package com.itdam.app.feature.medication

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.itdam.app.R
import com.itdam.app.designsystem.component.ComponentPreviewSurface
import com.itdam.app.designsystem.component.ComponentPreviews
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.component.iconPressClickable
import com.itdam.app.designsystem.theme.ItdamTheme

/** 복약 일정 한 페이지 안의 두 탭 */
internal enum class MedicationScheduleTab(
    internal val text: String,
) {
    /** 04-01 복약 기록 */
    RECORD("복약 기록"),

    /** 04-02 먹는 약 */
    LIST("먹는 약"),
}

/**
 * 04-01 · 04-02의 머리글, 왼쪽 [뒤로] · 가운데 두 탭 · 오른쪽 [trailing]
 * 글자가 커져 한 줄에 다 들어가지 않으면 [trailing]만 아랫줄 오른쪽으로 내림
 */
@Composable
internal fun MedicationScheduleHeader(
    selectedTab: MedicationScheduleTab,
    onBack: () -> Unit,
    onSelectTab: (MedicationScheduleTab) -> Unit,
    modifier: Modifier = Modifier,
    windowInsets: WindowInsets = WindowInsets.statusBars,
    trailing: @Composable () -> Unit = {},
) {
    Layout(
        modifier =
            modifier
                .fillMaxWidth()
                .background(ItdamTheme.colors.bgSurface)
                .windowInsetsPadding(windowInsets)
                .padding(horizontal = ItdamTheme.spacing.xs, vertical = ItdamTheme.spacing.xs),
        content = {
            BackButton(onClick = onBack)
            TabSwitch(selectedTab = selectedTab, onSelectTab = onSelectTab)
            Box { trailing() }
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val width = constraints.maxWidth
        val back = measurables[0].measure(loose)
        val tabs = measurables[1].measure(loose.copy(maxWidth = width - back.width))
        val trailingPlaceable = measurables[2].measure(loose)

        // 탭은 화면 가운데에 두고, 넓어져 [뒤로]와 겹치면 그 옆으로 밀어 냄
        val tabsX = maxOf((width - tabs.width) / 2, back.width)
        val fitsOneLine = tabsX + tabs.width + trailingPlaceable.width <= width
        val firstRowHeight = maxOf(back.height, tabs.height, if (fitsOneLine) trailingPlaceable.height else 0)
        val height = if (fitsOneLine) firstRowHeight else firstRowHeight + trailingPlaceable.height
        layout(width, height) {
            back.placeRelative(0, (firstRowHeight - back.height) / 2)
            tabs.placeRelative(tabsX, (firstRowHeight - tabs.height) / 2)
            trailingPlaceable.placeRelative(
                x = width - trailingPlaceable.width,
                y = if (fitsOneLine) (firstRowHeight - trailingPlaceable.height) / 2 else firstRowHeight,
            )
        }
    }
}

@Composable
private fun BackButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier.size(MinTouchSize).iconPressClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_back),
            contentDescription = BACK_DESCRIPTION,
            tint = ItdamTheme.colors.iconDefault,
            modifier = Modifier.size(BackIconSize),
        )
    }
}

/** 회색 바탕 위의 두 탭, 고른 탭만 파랑 */
@Composable
private fun TabSwitch(
    selectedTab: MedicationScheduleTab,
    onSelectTab: (MedicationScheduleTab) -> Unit,
) {
    val colors = ItdamTheme.colors
    val shape = RoundedCornerShape(ItdamTheme.radius.full)
    Row(
        modifier =
            Modifier
                .background(colors.bgCanvas, shape)
                .padding(ItdamTheme.spacing.xxs)
                .selectableGroup(),
    ) {
        MedicationScheduleTab.entries.forEach { tab ->
            val isSelected = tab == selectedTab
            Box(
                modifier =
                    Modifier
                        .weight(1f, fill = false)
                        .clip(shape)
                        .background(if (isSelected) colors.bgBrand else colors.bgCanvas)
                        .selectable(selected = isSelected, role = Role.Tab, onClick = { if (!isSelected) onSelectTab(tab) })
                        .heightIn(min = TabMinHeight)
                        .padding(horizontal = ItdamTheme.spacing.lg, vertical = ItdamTheme.spacing.sm),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tab.text,
                    style = ItdamTheme.typography.semiBold14,
                    color = if (isSelected) colors.textOnColor else colors.textDisabled,
                )
            }
        }
    }
}

private const val BACK_DESCRIPTION = "뒤로"
private val BackIconSize = 24.dp

// High fi 탭 높이 36은 누르는 영역 48보다 작아, 바탕까지 더해 48이 되는 높이로 둠
private val TabMinHeight = 44.dp

@ComponentPreviews
@Composable
private fun MedicationScheduleHeaderPreview() {
    ComponentPreviewSurface {
        MedicationScheduleHeader(
            selectedTab = MedicationScheduleTab.RECORD,
            onBack = {},
            onSelectTab = {},
            windowInsets = WindowInsets(0),
        )
    }
}
