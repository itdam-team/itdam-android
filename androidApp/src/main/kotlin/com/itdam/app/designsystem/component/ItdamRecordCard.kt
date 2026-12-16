package com.itdam.app.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.itdam.app.R
import com.itdam.app.designsystem.theme.ItdamPalette
import com.itdam.app.designsystem.theme.ItdamTheme

/** 연필 버튼을 TalkBack이 읽는 이름 (2026-12-15 사용자 결정) */
private const val EDIT_DESCRIPTION = "수정"

/** 연필 버튼의 보이는 칸, 누르는 영역은 Compose가 터치를 최소 48dp까지 넓혀 받음 (2026-12-16 사용자 결정) */
private val EditTouchBoxSize = 24.dp

/** 연필 아이콘 크기, High fi 18 × 19를 20으로 맞춤 (2026-12-15 사용자 결정) */
private val EditIconSize = 20.dp

// High fi 연필 #D3D4DA, 정보 태그 글자 #2C2C2C는 맞는 색 역할이 없어 원색을 씀
private val EditIconColor = ItdamPalette.gray300
private val InfoTagTextColor = ItdamPalette.gray800

/**
 * 입력한 기록 하나를 보여 주는 카드, 위에 제목과 연필 수정 버튼, 아래에 회색 정보 태그 표시 (High fi 기록 카드 기준)
 * [tags]는 기간처럼 기록에 딸린 짧은 정보, [onEdit]이 없으면 연필 버튼을 숨김
 */
@Composable
internal fun ItdamRecordCard(
    title: String,
    modifier: Modifier = Modifier,
    tags: List<String> = emptyList(),
    onEdit: (() -> Unit)? = null,
) {
    val colors = ItdamTheme.colors
    val shape = RoundedCornerShape(ItdamTheme.radius.md)

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(colors.bgSurface, shape)
                .border(BorderWidth, colors.borderDefault, shape)
                // High fi 안쪽 여백 15를 lg로 맞춤 (2026-12-15 사용자 결정)
                .padding(ItdamTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        ) {
            Text(
                text = title,
                style = ItdamTheme.typography.medium16,
                color = colors.textPrimary,
                modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
            )
            onEdit?.let { EditButton(onClick = it) }
        }
        if (tags.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
            ) {
                tags.forEach { ItdamInfoTag(text = it) }
            }
        }
    }
}

/** 기록 카드 오른쪽 위 연필 수정 버튼 */
@Composable
private fun EditButton(onClick: () -> Unit) {
    Box(
        modifier =
            Modifier
                .size(EditTouchBoxSize)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { contentDescription = EDIT_DESCRIPTION },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_edit),
            contentDescription = null,
            tint = EditIconColor,
            modifier = Modifier.size(EditIconSize),
        )
    }
}

/** 회색 정보 태그, 기록 카드 아래 기간 같은 정보 표시 */
@Composable
internal fun ItdamInfoTag(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = ItdamTheme.typography.medium12,
        color = InfoTagTextColor,
        modifier =
            modifier
                .background(ItdamTheme.colors.bgCanvas, RoundedCornerShape(ItdamTheme.radius.xs))
                // High fi 위아래 4 · 좌우 5를 xs로 맞춤 (2026-12-15 사용자 결정)
                .padding(ItdamTheme.spacing.xs),
    )
}

private const val PREVIEW_TITLE = "맹장수술"
private const val PREVIEW_PERIOD = "2024년 1월 1일 ~ 2024년 1월 3일"

@ComponentPreviews
@Composable
private fun ItdamRecordCardPreview() {
    ComponentPreviewSurface {
        ItdamRecordCard(title = PREVIEW_TITLE, tags = listOf(PREVIEW_PERIOD), onEdit = {})
        ItdamRecordCard(title = PREVIEW_TITLE)
    }
}

@ComponentPreviews
@Composable
private fun ItdamInfoTagPreview() {
    ComponentPreviewSurface {
        ItdamInfoTag(text = PREVIEW_PERIOD)
    }
}
