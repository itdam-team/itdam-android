package com.itdam.app.feature.visit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.VisitCard
import com.itdam.app.domain.rule.VisitCardAction
import com.itdam.app.feature.home.HomeCardButton
import com.itdam.app.feature.home.fullDayText

/** 『D-Day』 · 『D-n』 칩, 02-01 홈 · 03-01 진료 전체보기 · 03-04 진료 선택 카드의 남은 날 */
@Composable
internal fun DaysLeftChip(daysLeft: Int) {
    Box(
        modifier =
            Modifier
                .heightIn(min = ChipHeight)
                .background(ItdamTheme.colors.bgBrandSubtle, CircleShape)
                .padding(horizontal = ItdamTheme.spacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (daysLeft == 0) D_DAY_TEXT else "$D_PREFIX$daysLeft",
            style = ItdamTheme.typography.medium12,
            color = ItdamTheme.colors.textBrand,
        )
    }
}

/**
 * 진료 카드 버튼 줄, 02-01 홈과 03-01 진료 전체보기에서 씀
 * 버튼 하나는 검정 가득, 두 개는 왼쪽 검정 [메모 추가]와 오른쪽 파랑, [진료 요약 작성]은 하나여도 파랑 (High fi 03-01)
 */
@Composable
internal fun VisitCardButtons(
    actions: List<VisitCardAction>,
    onAction: (VisitCardAction) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md)) {
        actions.forEachIndexed { index, action ->
            val isPrimary = (actions.size > 1 && index == actions.lastIndex) || action == VisitCardAction.WRITE_SUMMARY
            HomeCardButton(
                text = action.text(),
                containerColor = if (isPrimary) ItdamTheme.colors.bgBrand else ItdamTheme.colors.bgInverse,
                onClick = { onAction(action) },
                modifier =
                    Modifier.weight(
                        when {
                            actions.size == 1 -> 1f
                            index == actions.lastIndex -> PRIMARY_BUTTON_WEIGHT
                            else -> SIDE_BUTTON_WEIGHT
                        },
                    ),
            )
        }
    }
}

/**
 * 이 버튼으로 03-05 커닝페이퍼를 열 때 미리 적는 상태인지
 * 화면정의서 02-01 · 03-05: [진료 준비 메모 작성] · [메모 추가]는 언제나 미리 적는 상태, [진료 시작]은 진료 중 상태
 */
internal val VisitCardAction.opensCheatSheetWritingAhead: Boolean
    get() = this != VisitCardAction.START_VISIT

/**
 * 「11월 22일 일요일 · 오후 2시」, 분이 있으면 「오후 2시 30분」, 시각이 없으면 「11월 22일 일요일」
 * [separator]는 날짜와 시각 사이 글자, 03-03 · 03-04는 가운뎃점 없이 [VISIT_TIME_SPACE]
 */
internal fun VisitCard.visitDateTimeText(separator: String = VISIT_TIME_DOT): String {
    val time = time ?: return date.fullDayText()
    val hour12 = (time.hour % HALF_DAY_HOURS).let { if (it == 0) HALF_DAY_HOURS else it }
    val period = if (time.hour < HALF_DAY_HOURS) AM_TEXT else PM_TEXT
    val minuteText = if (time.minute == 0) "" else " ${time.minute}$MINUTE_SUFFIX"
    return "${date.fullDayText()}$separator$period $hour12$HOUR_SUFFIX$minuteText"
}

/** 02-01 홈 · 03-01 진료 전체보기 카드의 날짜와 시각 사이 */
internal const val VISIT_TIME_DOT = " · "

/** 03-03 진료 확인 팝업 · 03-04 진료 선택 카드의 날짜와 시각 사이 */
internal const val VISIT_TIME_SPACE = " "

private fun VisitCardAction.text(): String =
    when (this) {
        VisitCardAction.WRITE_PREP_MEMO -> WRITE_PREP_MEMO_TEXT
        VisitCardAction.ADD_MEMO -> ADD_MEMO_TEXT
        VisitCardAction.START_VISIT -> START_VISIT_TEXT
        VisitCardAction.WRITE_SUMMARY -> WRITE_SUMMARY_TEXT
        VisitCardAction.VIEW_SUMMARY -> VIEW_SUMMARY_TEXT
    }

private const val WRITE_PREP_MEMO_TEXT = "진료 준비 메모 작성"
private const val ADD_MEMO_TEXT = "메모 추가"
private const val START_VISIT_TEXT = "진료 시작"
private const val WRITE_SUMMARY_TEXT = "진료 요약 작성"
private const val VIEW_SUMMARY_TEXT = "진료 요약 보기"
private const val D_DAY_TEXT = "D-Day"
private const val D_PREFIX = "D-"
private const val AM_TEXT = "오전"
private const val PM_TEXT = "오후"
private const val HOUR_SUFFIX = "시"
private const val MINUTE_SUFFIX = "분"
private const val HALF_DAY_HOURS = 12

// High fi 두 버튼 폭 102 : 208
private const val SIDE_BUTTON_WEIGHT = 102f
private const val PRIMARY_BUTTON_WEIGHT = 208f
private val ChipHeight = 17.dp
