package com.itdam.app.feature.healthcard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.itdam.app.R
import com.itdam.app.designsystem.component.ComponentPreviewSurface
import com.itdam.app.designsystem.component.ComponentPreviews
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.component.ItdamButtonSize
import com.itdam.app.designsystem.component.pressColorClickable
import com.itdam.app.designsystem.theme.ItdamPalette
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.QuestionnaireItem

/** 문진에 미응답 항목이 있을 때의 검은 안내 카드, 카드나 [이어서 작성]을 누르면 첫 미응답 항목으로 이동 */
@Composable
internal fun CompleteCardGuide(
    answeredCount: Int,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(ItdamTheme.radius.xl)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .background(ItdamTheme.colors.bgInverse, shape)
                .clickable(role = Role.Button, onClick = onContinue)
                .padding(horizontal = ItdamTheme.spacing.xl, vertical = ItdamTheme.spacing.md),
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CardTexts(
            title = COMPLETE_TITLE,
            description = "$CHECKLIST ${QuestionnaireItem.entries.size}개 항목 중 ${answeredCount}개 입력 완료",
            modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
        )
        ItdamButton(text = CONTINUE, onClick = onContinue, size = ItdamButtonSize.Small)
    }
}

/** 맨 아래 파란 [현재 진료중이신가요?] 버튼, 오늘 진료를 조회하는 동안은 [enabled]를 꺼 두 번 눌리지 않게 함 */
@Composable
internal fun InVisitButton(
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(ItdamTheme.radius.xl)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .pressColorClickable(
                    shape = shape,
                    color = if (enabled) ItdamTheme.colors.bgBrand else DisabledContainerColor,
                    pressedColor = ItdamTheme.colors.bgBrandPressed,
                    onClick = onClick,
                    enabled = enabled,
                ).padding(horizontal = ItdamTheme.spacing.xl, vertical = ItdamTheme.spacing.lg),
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CardTexts(title = IN_VISIT_TITLE, description = IN_VISIT_GUIDE, modifier = Modifier.weight(FILL_REMAINING_WEIGHT))
        Icon(
            painter = painterResource(R.drawable.ic_arrow_forward),
            contentDescription = null,
            tint = ItdamTheme.colors.iconOnColor,
            modifier = Modifier.size(ArrowIconSize),
        )
    }
}

/** 어두운 바탕 위의 흰 제목과 설명, High fi 제목 Bold 15는 semiBold16으로 맞춤 */
@Composable
private fun CardTexts(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xxs)) {
        Text(text = title, style = ItdamTheme.typography.semiBold16, color = ItdamTheme.colors.textOnColor)
        Text(text = description, style = ItdamTheme.typography.medium12, color = ItdamTheme.colors.textOnColor)
    }
}

private const val COMPLETE_TITLE = "건강 카드를 완성해 주세요"
private const val CHECKLIST = "체크리스트"
private const val CONTINUE = "이어서 작성"
private const val IN_VISIT_TITLE = "현재 진료중이신가요?"

// 임시 - 설명 줄 문구 확정되면 교체
private const val IN_VISIT_GUIDE = "바로 진료 플로우로 진입할 수 있어요"

private val ArrowIconSize = 24.dp

// 공용 버튼의 꺼진 바탕과 같은 색
private val DisabledContainerColor = ItdamPalette.primary100

@ComponentPreviews
@Composable
private fun HealthCardActionCardsPreview() {
    ComponentPreviewSurface {
        CompleteCardGuide(answeredCount = 3, onContinue = {})
        InVisitButton(onClick = {}, enabled = true)
        InVisitButton(onClick = {}, enabled = false)
    }
}
