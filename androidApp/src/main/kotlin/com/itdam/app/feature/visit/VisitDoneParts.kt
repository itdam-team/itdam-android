package com.itdam.app.feature.visit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.itdam.app.R
import com.itdam.app.designsystem.component.BorderWidth
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.theme.ItdamTheme

/**
 * 진료 흐름을 마친 화면의 가운데 내용, 말풍선 · 의사 캐릭터 · 제목 · 안내
 * 03-02 등록 완료 · 03-10 완료 · 04-07 약 등록 완료에서 쓰고, [bubbleText]가 없으면 말풍선 없이, [below]는 안내 아래에 더 둘 내용
 */
@Composable
internal fun VisitDoneContent(
    bubbleText: String?,
    title: String,
    guide: String,
    modifier: Modifier = Modifier,
    below: @Composable ColumnScope.() -> Unit = {},
) {
    val spacing = ItdamTheme.spacing
    // 01-13 단계 완료와 같게 화면 높이를 채운 뒤 가운데에 두고, 글자가 커져 넘치면 스크롤
    BoxWithConstraints(modifier = modifier) {
        Column(
            modifier =
                Modifier
                    .heightIn(min = maxHeight)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(all = spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.weight(FILL_REMAINING_WEIGHT))
            bubbleText?.let {
                SpeechBubble(text = it)
                // High fi 말풍선과 그림 사이 15를 디자인 시스템 lg로 맞춤
                Spacer(modifier = Modifier.height(spacing.lg))
            }
            // 꾸미는 그림이라 화면 읽기에서 건너뜀, 01-13 단계 완료와 같은 캐릭터
            Image(painter = painterResource(R.drawable.img_doctor), contentDescription = null)
            // High fi 26, 간격 토큰에 맞는 값이 없어 xl + xs로 맞춤 (01-13과 같음)
            Spacer(modifier = Modifier.height(spacing.xl + spacing.xs))
            Text(
                text = title,
                style = ItdamTheme.typography.semiBold20,
                color = ItdamTheme.colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(modifier = Modifier.height(spacing.sm))
            Text(
                text = guide,
                style = ItdamTheme.typography.medium14,
                color = ItdamTheme.colors.textTertiary,
                textAlign = TextAlign.Center,
            )
            below()
            Spacer(modifier = Modifier.weight(FILL_REMAINING_WEIGHT))
        }
    }
}

/** 파란 테두리 말풍선, 아래 가운데에 꼬리 (High fi 진료 추가 완료 · 레포트 작성 완료) */
@Composable
private fun SpeechBubble(text: String) {
    val colors = ItdamTheme.colors
    val shape = RoundedCornerShape(ItdamTheme.radius.xl)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = text,
            style = ItdamTheme.typography.semiBold16,
            color = colors.textBrand,
            textAlign = TextAlign.Center,
            modifier =
                Modifier
                    .background(colors.bgSurface, shape)
                    .border(BorderWidth, colors.borderBrand, shape)
                    // High fi 좌우 27.7을 xl + sm으로 맞춤
                    .padding(horizontal = ItdamTheme.spacing.xl + ItdamTheme.spacing.sm, vertical = ItdamTheme.spacing.sm),
        )
        // 꼬리를 테두리 한 줄만큼 위로 올려 말풍선 테두리와 이어지게 함
        Canvas(modifier = Modifier.size(width = BubbleTailWidth, height = DoneBubbleTailHeight).offset(y = -BorderWidth)) {
            val tail =
                Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width / 2, size.height)
                    lineTo(size.width, 0f)
                }
            drawPath(tail, color = colors.bgSurface)
            drawPath(tail, color = colors.borderBrand, style = Stroke(width = BorderWidth.toPx()))
        }
    }
}

/** 진료 흐름을 마친 화면의 아래 버튼 */
internal const val VISIT_DONE_GO_HOME = "홈으로"

/** 말풍선 꼬리 크기, High fi 말풍선 높이 50.19에서 몸통 41.09를 뺀 9 */
private val BubbleTailWidth = 12.dp
internal val DoneBubbleTailHeight = 9.dp
