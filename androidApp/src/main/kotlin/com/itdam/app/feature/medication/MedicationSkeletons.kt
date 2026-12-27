package com.itdam.app.feature.medication

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.component.SkeletonBlock
import com.itdam.app.designsystem.component.SkeletonText
import com.itdam.app.designsystem.theme.ItdamTheme

/** 복약 체크의 시간대 하나 자리, 시간대 제목 · 동그라미와 묶음 한 줄, 02-01 홈과 04-01 복약 기록의 뼈대 안에서 씀 */
@Composable
internal fun TimeSlotSkeleton() {
    Row(modifier = Modifier.fillMaxWidth().heightIn(min = MinTouchSize), verticalAlignment = Alignment.CenterVertically) {
        SkeletonText(style = ItdamTheme.typography.medium16, modifier = Modifier.width(TimeSlotNameWidth))
        Spacer(modifier = Modifier.weight(FILL_REMAINING_WEIGHT))
        SkeletonBlock(modifier = Modifier.size(BundleCircleSize), shape = CircleShape)
    }
    Spacer(modifier = Modifier.height(ItdamTheme.spacing.md))
    SkeletonBlock(
        modifier = Modifier.fillMaxWidth().height(MinTouchSize + ItdamTheme.spacing.xs * 2),
        shape = RoundedCornerShape(ItdamTheme.radius.xl),
    )
}

private val TimeSlotNameWidth = 48.dp
