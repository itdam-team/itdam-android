package com.itdam.app.feature.medication

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.itdam.app.R
import com.itdam.app.designsystem.component.ComponentPreviewSurface
import com.itdam.app.designsystem.component.ComponentPreviews
import com.itdam.app.designsystem.component.ItdamBottomButton
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.component.ItdamButtonType
import com.itdam.app.designsystem.component.ItdamInfoTag
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.component.iconPressClickable
import com.itdam.app.designsystem.component.pressColorClickable
import com.itdam.app.designsystem.theme.ItdamPalette
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.MedicationInput
import com.itdam.app.domain.model.MedicationStorage
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.MedicationTiming
import com.itdam.app.domain.rule.MedicationDraft
import com.itdam.app.domain.rule.toDraft
import com.itdam.app.feature.home.monthDayText
import kotlinx.datetime.LocalDate

/**
 * 약 한 줄, 왼쪽 약 사진(없으면 기본 알약 아이콘) · 이름 · 먹는 양 칩과 아래에 용법 · 시간대 · 보관 · 끝나는 날 칩, 오른쪽 연필
 * 끝나는 날은 [startDate]부터 셈, 약봉투 사진에서 읽지 못한 칸이 있으면 아래 칩 맨 앞에 "확인 필요"
 */
@Composable
internal fun MedicationInfoRow(
    medication: MedicationDraft,
    startDate: LocalDate,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
    endedLabel: String? = null,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm)) {
        MedicationTitleRow(
            title = medication.name.ifBlank { UNREAD_NAME_TEXT },
            chipText = medication.amountText(),
            onEdit = onEdit,
            editDescription = "${medication.name} $EDIT_DESCRIPTION",
            leading = { EnlargeableMedicationThumbnail(imageUrl = medication.imageUrl, medicationName = medication.name) },
        )
        InfoTags(
            tags = listOfNotNull(endedLabel) + medication.tags(startDate),
            highlight = NEEDS_CHECK_TEXT.takeIf { medication.needsCheck.isNotEmpty() },
        )
    }
}

/** 왼쪽 그림([leading]) · 이름 · 작은 회색 칩과 오른쪽 연필, 이름과 칩이 넘치면 칩을 이름 아래로 내림 */
@Composable
internal fun MedicationTitleRow(
    title: String,
    chipText: String,
    onEdit: (() -> Unit)?,
    editDescription: String,
    modifier: Modifier = Modifier,
    leading: @Composable () -> Unit = { PillIcon() },
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
    ) {
        leading()
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xs),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = title, style = ItdamTheme.typography.medium16, color = ItdamTheme.colors.textPrimary)
            if (chipText.isNotEmpty()) {
                Text(
                    text = chipText,
                    style = ItdamTheme.typography.medium10,
                    color = ItdamTheme.colors.textSecondary,
                    modifier =
                        Modifier
                            .background(ItdamTheme.colors.bgCanvas, RoundedCornerShape(ItdamTheme.radius.md))
                            .padding(horizontal = ItdamTheme.spacing.md, vertical = ItdamTheme.spacing.xxs),
                )
            }
        }
        if (onEdit != null) {
            Box(
                // 보이는 칸은 High fi 24, 누르는 영역은 Compose가 터치를 최소 48까지 넓혀 받음
                modifier = Modifier.size(EditTouchBoxSize).iconPressClickable(onClick = onEdit),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_edit),
                    contentDescription = editDescription,
                    tint = EditIconColor,
                    modifier = Modifier.size(EditIconSize),
                )
            }
        }
    }
}

/** 약봉투를 나타내는 알약 아이콘 */
@Composable
private fun PillIcon() {
    Icon(
        painter = painterResource(R.drawable.ic_pill_outline),
        contentDescription = null,
        tint = ItdamTheme.colors.iconSecondary,
        modifier = Modifier.size(PillIconSize),
    )
}

/** 회색 정보 칩 여러 개, 넘치면 다음 줄로 내림, [highlight]는 맨 앞에 파랑 칩으로 표시 */
@Composable
internal fun InfoTags(
    tags: List<String>,
    modifier: Modifier = Modifier,
    highlight: String? = null,
) {
    if (tags.isEmpty() && highlight == null) return
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        highlight?.let { SmallChip(text = it, isAsNeeded = false) }
        tags.forEach { ItdamInfoTag(text = it) }
    }
}

/** [MedicationAddButton]의 아이콘, High fi에서 +는 글자 왼쪽 · 알약은 글자 오른쪽 */
internal enum class MedicationAddIcon {
    Plus,
    Pill,
}

/** 흰 바탕 · 파랑 테두리에 아이콘과 글자를 둔 버튼, 꺼지면 회색 테두리와 흐린 글자 (High fi 04-04의 두 버튼) */
@Composable
internal fun MedicationAddButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: MedicationAddIcon = MedicationAddIcon.Plus,
) {
    val colors = ItdamTheme.colors
    val shape = RoundedCornerShape(ItdamTheme.radius.md)
    val contentColor = if (enabled) colors.textBrand else colors.textDisabled
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = MinTouchSize)
                .pressColorClickable(
                    shape = shape,
                    color = colors.bgSurface,
                    pressedColor = colors.bgBrandSubtle,
                    onClick = onClick,
                    enabled = enabled,
                ).border(BorderWidth, if (enabled) colors.borderBrand else colors.borderDefault, shape)
                .padding(horizontal = ItdamTheme.spacing.lg, vertical = ItdamTheme.spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon == MedicationAddIcon.Plus) {
            Icon(
                painter = painterResource(R.drawable.ic_add),
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(AddIconSize),
            )
        }
        Text(
            text = text,
            style = ItdamTheme.typography.semiBold14,
            color = contentColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (icon == MedicationAddIcon.Pill) {
            Icon(
                painter = painterResource(R.drawable.ic_pill_outline),
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(AddIconSize),
            )
        }
    }
}

/** 약 목록 상자, 약마다 구분선으로 나누고 연필을 누르면 그 자리로 [onEdit], [endedLabel]이 있는 자리의 약은 아래 칩 맨 앞에 표시 */
@Composable
internal fun MedicationListBox(
    medications: List<MedicationDraft>,
    startDate: LocalDate,
    onEdit: (Int) -> Unit,
    modifier: Modifier = Modifier,
    endedLabel: (Int) -> String? = { null },
) {
    val shape = RoundedCornerShape(ItdamTheme.radius.md)
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(ItdamTheme.colors.bgSurface, shape)
                .border(BorderWidth, ItdamTheme.colors.borderDefault, shape)
                .padding(ItdamTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
    ) {
        medications.forEachIndexed { index, medication ->
            if (index > 0) {
                Box(modifier = Modifier.fillMaxWidth().height(BorderWidth).background(DividerColor))
            }
            MedicationInfoRow(
                medication = medication,
                startDate = startDate,
                onEdit = { onEdit(index) },
                endedLabel = endedLabel(index),
            )
        }
    }
}

/** 화면 아래 큰 버튼과 그 위에 누를 수 없는 이유 한 줄, [deleteText]가 있으면 큰 버튼 왼쪽에 작은 테두리 버튼 */
@Composable
internal fun MedicationBottomButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean,
    blockedReason: String?,
    modifier: Modifier = Modifier,
    deleteText: String? = null,
    onDelete: () -> Unit = {},
    deleteEnabled: Boolean = true,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        blockedReason?.let {
            Text(
                text = it,
                style = ItdamTheme.typography.regular14,
                color = ItdamTheme.colors.textSecondary,
                modifier = Modifier.padding(start = ItdamTheme.spacing.xl, end = ItdamTheme.spacing.xl, bottom = ItdamTheme.spacing.sm),
            )
        }
        if (deleteText == null) {
            ItdamBottomButton(text = text, onClick = onClick, enabled = enabled)
        } else {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(start = ItdamTheme.spacing.xl, end = ItdamTheme.spacing.xl, bottom = ItdamTheme.spacing.lg)
                        // 글자가 커져 한쪽 버튼이 두 줄이 되어도 두 버튼 높이를 맞춤
                        .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
            ) {
                ItdamButton(
                    text = deleteText,
                    onClick = onDelete,
                    type = ItdamButtonType.Secondary,
                    enabled = deleteEnabled,
                    modifier = Modifier.fillMaxHeight(),
                )
                ItdamButton(text = text, onClick = onClick, enabled = enabled, modifier = Modifier.weight(1f).fillMaxHeight())
            }
        }
    }
}

/** 이름 옆 칩, 「1정씩 · 2회 · 7일분」에서 없는 값은 뺌 */
private fun MedicationDraft.amountText(): String {
    val input = toInput()
    return listOfNotNull(
        input.dose.takeIf { it.isNotEmpty() }?.let { "$it$DOSE_SUFFIX" },
        input.timesPerDay?.takeIf { it > 0 }?.let { "$it$TIMES_SUFFIX" },
        input.days?.let { "$it$DAYS_SUFFIX" },
    ).joinToString(VALUE_SEPARATOR)
}

/**
 * 아래 칩, 용법 · 시간대 · 보관 · 끝나는 날(없으면 계속 먹어요), 필요할 때 먹는 약은 끝나는 날 없음
 * 읽지 못한 시간대와 투약일수는 추측하지 않고 뺌
 */
private fun MedicationDraft.tags(startDate: LocalDate): List<String> =
    listOfNotNull(
        timing?.text(),
        timeSlots.sorted().takeIf { it.isNotEmpty() }?.joinToString(TIME_SLOT_SEPARATOR) { it.text() },
        storage?.text(),
        when {
            isAsNeeded -> null
            isContinuous -> CONTINUOUS_TEXT
            else -> endDate(startDate)?.let { "${it.monthDayText()}$UNTIL_SUFFIX" }
        },
    )

/** 약봉투 사진에서 읽지 못해 확인이 필요한 약과 칸에 붙이는 말 */
internal const val NEEDS_CHECK_TEXT = "확인 필요"
internal const val NOTIFICATION_LABEL = "이 약의 복약 알림을 받을까요?"
internal const val NOTIFICATION_ON = "받을게요"
internal const val NOTIFICATION_OFF = "안 받을게요"
private const val UNREAD_NAME_TEXT = "약 이름 확인 필요"
private const val EDIT_DESCRIPTION = "수정"
private const val DOSE_SUFFIX = "씩"
private const val TIMES_SUFFIX = "회"
private const val DAYS_SUFFIX = "일분"
private const val UNTIL_SUFFIX = "까지"
private const val CONTINUOUS_TEXT = "계속 먹어요"
private const val VALUE_SEPARATOR = " · "
private const val TIME_SLOT_SEPARATOR = ", "

private val PillIconSize = 24.dp
private val AddIconSize = 20.dp
private val EditIconSize = 20.dp
private val EditTouchBoxSize = 24.dp
private val BorderWidth = 1.dp

// High fi 연필 #A3A3A3, 맞는 색 역할이 없어 원색을 씀
private val EditIconColor = ItdamPalette.gray400

// High fi 구분선 #EEEEEE, 맞는 색 역할이 없어 원색을 씀
private val DividerColor = ItdamPalette.gray200

/** 미리보기에 쓰는 가상 약 세 개, 날수가 정해진 약 · 계속 먹는 약 · 필요할 때 먹는 약 */
internal val PreviewMedicationInputs =
    listOf(
        MedicationInput(
            name = "가상약A정",
            dose = "1정",
            timeSlots = setOf(MedicationTimeSlot.MORNING, MedicationTimeSlot.LUNCH),
            timing = MedicationTiming.AFTER_MEAL,
            days = 7,
            storage = MedicationStorage.ROOM_TEMPERATURE,
        ),
        MedicationInput(name = "가상약B정", dose = "1정", timeSlots = setOf(MedicationTimeSlot.MORNING)),
        MedicationInput(name = "예시진통정", dose = "1정", timeSlots = setOf(MedicationTimeSlot.AS_NEEDED)),
    )

@ComponentPreviews
@Composable
private fun MedicationInfoRowPreview() {
    ComponentPreviewSurface {
        Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg)) {
            PreviewMedicationInputs.forEach {
                MedicationInfoRow(medication = it.toDraft(), startDate = LocalDate(2026, 12, 22), onEdit = {})
            }
        }
    }
}

@ComponentPreviews
@Composable
private fun MedicationAddButtonPreview() {
    ComponentPreviewSurface {
        Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm)) {
            MedicationAddButton(text = "약 추가하기", onClick = {})
            MedicationAddButton(text = "직접 등록", onClick = {}, enabled = false)
        }
    }
}
