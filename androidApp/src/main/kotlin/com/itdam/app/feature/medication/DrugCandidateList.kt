package com.itdam.app.feature.medication

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.component.ComponentPreviewSurface
import com.itdam.app.designsystem.component.ComponentPreviews
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.component.pressColorClickable
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.DrugCandidate

/** 04-06 약 이름 칸 아래의 검색 후보, 사진과 이름만 보여 주고 다섯 줄이 넘으면 안에서 스크롤, 사진은 보이는 줄만 받음 */
@Composable
internal fun DrugCandidateList(
    candidates: List<DrugCandidate>,
    onSelect: (DrugCandidate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(ItdamTheme.radius.sm)
    LazyColumn(
        // 후보가 바뀌면 앞의 스크롤 자리를 버리고 맨 위부터 보여 줌
        state = remember(candidates) { LazyListState() },
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(max = MinTouchSize * VISIBLE_ROWS)
                .clip(shape)
                .background(ItdamTheme.colors.bgSurface)
                .border(BorderWidth, ItdamTheme.colors.borderDefault, shape),
    ) {
        items(candidates) { candidate -> CandidateRow(candidate = candidate, onClick = { onSelect(candidate) }) }
    }
}

@Composable
private fun CandidateRow(
    candidate: DrugCandidate,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = MinTouchSize)
                .pressColorClickable(
                    shape = RectangleShape,
                    color = ItdamTheme.colors.bgSurface,
                    pressedColor = ItdamTheme.colors.bgCanvas,
                    onClick = onClick,
                ).padding(horizontal = ItdamTheme.spacing.lg, vertical = ItdamTheme.spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MedicationThumbnail(imageUrl = candidate.imageUrl)
        Text(text = candidate.name, style = ItdamTheme.typography.medium16, color = ItdamTheme.colors.textPrimary)
    }
}

/** 한 번에 보이는 줄 수, 이름이 두 줄이면 더 적게 보임 */
private const val VISIBLE_ROWS = 5
private val BorderWidth = 1.dp

@ComponentPreviews
@Composable
private fun DrugCandidateListPreview() {
    ComponentPreviewSurface {
        DrugCandidateList(
            candidates =
                listOf("가상약A정", "가상약A정100밀리그램(가상성분수화물)", "가상약B정").map { DrugCandidate(code = it, name = it, imageUrl = null) },
            onSelect = {},
        )
    }
}
