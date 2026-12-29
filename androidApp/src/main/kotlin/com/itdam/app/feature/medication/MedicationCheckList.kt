package com.itdam.app.feature.medication

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itdam.app.R
import com.itdam.app.designsystem.component.ComponentPreviewSurface
import com.itdam.app.designsystem.component.ComponentPreviews
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.component.checkPressToggleable
import com.itdam.app.designsystem.component.collectPressColorAsState
import com.itdam.app.designsystem.component.contentPressClickable
import com.itdam.app.designsystem.component.iconPressIndication
import com.itdam.app.designsystem.theme.ItdamPalette
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.DailyMedicationChecks
import com.itdam.app.domain.model.DailyMedicationProgress
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.MedicationTiming
import com.itdam.app.domain.model.ScheduledBundle
import com.itdam.app.domain.model.ScheduledMedication
import com.itdam.app.domain.model.TimeSlotMedications
import com.itdam.app.domain.rule.isChecked
import com.itdam.app.feature.home.HomeCardButton
import kotlinx.datetime.LocalDate

/** 복약 체크 목록에서 사용자가 누르는 일 묶음 */
internal class MedicationCheckActions(
    val onTimeSlotTap: (TimeSlotMedications) -> Unit,
    val onBundleTap: (MedicationTimeSlot, ScheduledBundle) -> Unit,
    val onToggleExpanded: (MedicationTimeSlot, ScheduledBundle) -> Unit,
    val onMedicationTap: (MedicationTimeSlot, ScheduledBundle, ScheduledMedication) -> Unit,
)

/** 복약 체크 목록의 시간대 구역 모양 */
internal enum class MedicationCheckLayout {
    /** 02-01 홈, 흰 판 안에 시간대 제목과 묶음만 */
    Plain,

    /** 04-01 복약 기록, 회색 바탕 위에 시간대마다 테두리 상자 */
    OutlinedCards,
}

/**
 * 02-01 홈 · 04-01 복약 기록의 복약 체크 목록, 시간대마다 『다 먹었어요』와 묶음, 펼치면 약마다 체크
 * [canEdit]이 거짓이면 보기만 됨, [expandedBundleKeys]는 [expandedKey]로 만든 펼친 묶음
 */
@Composable
internal fun MedicationCheckList(
    timeSlots: List<TimeSlotMedications>,
    asNeededOnly: TimeSlotMedications?,
    expandedBundleKeys: Set<String>,
    canEdit: Boolean,
    actions: MedicationCheckActions,
    modifier: Modifier = Modifier,
    layout: MedicationCheckLayout = MedicationCheckLayout.Plain,
) {
    val isOutlined = layout == MedicationCheckLayout.OutlinedCards
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(if (isOutlined) ItdamTheme.spacing.lg else TimeSlotSpacing),
    ) {
        timeSlots.forEach { slot ->
            TimeSlotGroup(slot = slot, expandedBundleKeys = expandedBundleKeys, canEdit = canEdit, actions = actions, layout = layout)
        }
        // 필요할 때 먹는 약만 든 묶음은 시간대 제목 없이 맨 아래에 묶음만 표시
        asNeededOnly?.let { slot ->
            BundleList(slot = slot, expandedBundleKeys = expandedBundleKeys, canEdit = canEdit, actions = actions, layout = layout)
        }
    }
}

@Composable
private fun TimeSlotGroup(
    slot: TimeSlotMedications,
    expandedBundleKeys: Set<String>,
    canEdit: Boolean,
    actions: MedicationCheckActions,
    layout: MedicationCheckLayout,
) {
    val container =
        when (layout) {
            MedicationCheckLayout.Plain -> {
                Modifier
            }

            MedicationCheckLayout.OutlinedCards -> {
                Modifier
                    .border(BorderWidth, ItdamTheme.colors.borderDefault, RoundedCornerShape(ItdamTheme.radius.xxl))
                    .padding(horizontal = ItdamTheme.spacing.xl)
                    .padding(top = ItdamTheme.spacing.sm, bottom = ItdamTheme.spacing.xl)
            }
        }
    // 테두리 상자에서는 제목 줄의 누르는 영역 48이 High fi 글자 줄 26보다 커서, 그만큼 위아래 여백을 줄임
    val titleSpacing = if (layout == MedicationCheckLayout.OutlinedCards) ItdamTheme.spacing.xxs else ItdamTheme.spacing.md
    val interactionSource = remember { MutableInteractionSource() }
    Column(modifier = container) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = slot.timeSlot.text(),
                style = ItdamTheme.typography.medium16,
                color = ItdamTheme.colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            // 『다 먹었어요』와 동그라미를 함께 누름, 화면정의서의 [전체선택] 자리
            Row(
                modifier =
                    Modifier
                        .heightIn(min = MinTouchSize)
                        .checkPressToggleable(
                            value = slot.isChecked,
                            interactionSource = interactionSource,
                            enabled = canEdit,
                            onValueChange = { actions.onTimeSlotTap(slot) },
                        ),
                horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = ALL_TAKEN_TEXT, style = ItdamTheme.typography.medium16, color = ItdamTheme.colors.textPrimary)
                CheckCircle(checked = slot.isChecked, size = BundleCircleSize, pressInteractionSource = interactionSource)
            }
        }
        Spacer(modifier = Modifier.height(titleSpacing))
        BundleList(slot = slot, expandedBundleKeys = expandedBundleKeys, canEdit = canEdit, actions = actions, layout = layout)
    }
}

@Composable
private fun BundleList(
    slot: TimeSlotMedications,
    expandedBundleKeys: Set<String>,
    canEdit: Boolean,
    actions: MedicationCheckActions,
    layout: MedicationCheckLayout,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md)) {
        slot.bundles.forEach { bundle ->
            BundleItem(
                timeSlot = slot.timeSlot,
                bundle = bundle,
                isExpanded = expandedKey(slot.timeSlot, bundle) in expandedBundleKeys,
                canEdit = canEdit,
                actions = actions,
                layout = layout,
            )
        }
    }
}

/** 묶음 한 줄, 접히면 테두리 줄이고 펼치면 그 안에 약마다 체크, 홈의 흰 판에서는 펼친 상자를 회색으로 구분 */
@Composable
private fun BundleItem(
    timeSlot: MedicationTimeSlot,
    bundle: ScheduledBundle,
    isExpanded: Boolean,
    canEdit: Boolean,
    actions: MedicationCheckActions,
    layout: MedicationCheckLayout,
) {
    val colors = ItdamTheme.colors
    val spacing = ItdamTheme.spacing
    val shape = RoundedCornerShape(ItdamTheme.radius.xl)
    val interactionSource = remember { MutableInteractionSource() }
    val container =
        if (isExpanded && layout == MedicationCheckLayout.Plain) {
            Modifier.background(colors.bgCanvas, shape)
        } else {
            Modifier
                .background(colors.bgSurface, shape)
                .border(BorderWidth, colors.borderDefault, shape)
        }
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .then(container)
                .padding(horizontal = spacing.lg, vertical = spacing.xs),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm), verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier =
                    Modifier
                        .weight(1f)
                        .heightIn(min = MinTouchSize)
                        .checkPressToggleable(
                            value = bundle.isChecked,
                            interactionSource = interactionSource,
                            enabled = canEdit,
                            onValueChange = { actions.onBundleTap(timeSlot, bundle) },
                        ),
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CheckCircle(checked = bundle.isChecked, size = BundleCircleSize, pressInteractionSource = interactionSource)
                // 이름과 용법 칩이 한 줄에 다 들어가지 않으면 칩을 이름 아래로 내림
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = bundle.name, style = ItdamTheme.typography.medium16, color = colors.textPrimary)
                    bundle.timings.forEach { timing -> SmallChip(text = timing.text(), isAsNeeded = false) }
                }
            }
            ExpandButton(
                isExpanded = isExpanded,
                isOutlined = layout == MedicationCheckLayout.OutlinedCards,
                onClick = { actions.onToggleExpanded(timeSlot, bundle) },
            )
        }
        if (isExpanded) {
            Column(modifier = Modifier.padding(horizontal = spacing.xs, vertical = spacing.xs)) {
                bundle.medications.forEach { medication ->
                    MedicationRow(
                        medication = medication,
                        canEdit = canEdit,
                        onTap = { actions.onMedicationTap(timeSlot, bundle, medication) },
                    )
                }
            }
        }
    }
}

/** 펼친 묶음의 약 한 줄, 이름과 한 번에 먹는 양 */
@Composable
private fun MedicationRow(
    medication: ScheduledMedication,
    canEdit: Boolean,
    onTap: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = MinTouchSize)
                .checkPressToggleable(
                    value = medication.isChecked,
                    interactionSource = interactionSource,
                    enabled = canEdit,
                    onValueChange = { onTap() },
                ),
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CheckCircle(checked = medication.isChecked, size = MedicationCircleSize, pressInteractionSource = interactionSource)
        Text(
            text = "${medication.name} ${medication.dose}",
            style = ItdamTheme.typography.medium14,
            color = ItdamTheme.colors.textPrimary,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (medication.isAsNeeded) SmallChip(text = AS_NEEDED_CHIP_TEXT, isAsNeeded = true)
    }
}

/** 『전체보기 ∨』 · 『접기 ∧』, 홈은 작은 회색 상자 · 04-01은 바탕 없이 조금 큰 글자 */
@Composable
private fun ExpandButton(
    isExpanded: Boolean,
    isOutlined: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectPressColorAsState()
    val touchModifier = Modifier.heightIn(min = MinTouchSize)
    Box(
        modifier =
            if (isOutlined) {
                touchModifier.contentPressClickable(onClick = onClick)
            } else {
                // 바탕이 있는 홈의 버튼은 물결 효과 대신 바탕색으로 눌림 표시
                touchModifier.clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick)
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier =
                Modifier
                    .background(
                        when {
                            isOutlined -> ItdamTheme.colors.bgSurface
                            isPressed -> ItdamTheme.colors.bgSurfaceSubtle
                            else -> ItdamTheme.colors.bgCanvas
                        },
                        RoundedCornerShape(ItdamTheme.radius.xs),
                    ).padding(horizontal = ItdamTheme.spacing.sm, vertical = ItdamTheme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (isExpanded) COLLAPSE_TEXT else EXPAND_TEXT,
                style = if (isOutlined) ItdamTheme.typography.medium12 else ItdamTheme.typography.medium10,
                color = ItdamTheme.colors.textSecondary,
            )
            Icon(
                painter = painterResource(R.drawable.ic_expand_small),
                contentDescription = null,
                tint = ItdamTheme.colors.iconSecondary,
                modifier = Modifier.size(ExpandIconSize).rotate(if (isExpanded) HALF_TURN else 0f),
            )
        }
    }
}

/** 용법 칩(옅은 파랑) · 『필요할 때만』 칩(회색) */
@Composable
internal fun SmallChip(
    text: String,
    isAsNeeded: Boolean,
) {
    Box(
        modifier =
            Modifier
                .heightIn(min = ChipHeight)
                .background(
                    if (isAsNeeded) ItdamPalette.gray600 else ItdamTheme.colors.bgBrandSubtle,
                    RoundedCornerShape(ItdamTheme.radius.md),
                ).padding(horizontal = if (isAsNeeded) ItdamTheme.spacing.md else ItdamTheme.spacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = ItdamTheme.typography.medium10,
            color = if (isAsNeeded) ItdamTheme.colors.textOnColor else ItdamTheme.colors.textBrand,
            maxLines = 1,
        )
    }
}

/** 체크 동그라미, 체크면 파랑 바탕에 흰 체크 · 아니면 회색 테두리 빈 동그라미, 줄을 누르는 동안의 눌림은 [pressInteractionSource]로 여기에만 표시 */
@Composable
private fun CheckCircle(
    checked: Boolean,
    size: Dp,
    pressInteractionSource: InteractionSource,
) {
    val colors = ItdamTheme.colors
    Box(
        modifier =
            Modifier
                .iconPressIndication(pressInteractionSource)
                .size(size)
                .background(if (checked) colors.bgBrand else colors.bgCanvas, CircleShape)
                .border(BorderWidth, if (checked) colors.bgBrand else colors.borderDefault, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = colors.iconOnColor,
                modifier = Modifier.size(size),
            )
        }
    }
}

/** 등록한 약이 없을 때, 예정된 진료 없음 카드와 같은 틀 */
@Composable
internal fun NoMedicationContent(onRegister: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = NO_MEDICATION_TEXT,
            style = ItdamTheme.typography.regular16,
            color = ItdamTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(ItdamTheme.spacing.lg))
        HomeCardButton(
            text = REGISTER_TEXT,
            onClick = onRegister,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** 등록한 약은 있지만 그 날짜에 먹는 약이 없을 때, 등록은 이미 했으므로 버튼 없이 문구만 */
@Composable
internal fun NoMedicationOnDayText(modifier: Modifier = Modifier) {
    Text(
        text = NO_MEDICATION_ON_DAY_TEXT,
        style = ItdamTheme.typography.regular16,
        color = ItdamTheme.colors.textSecondary,
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth(),
    )
}

/** 펼친 묶음을 가리키는 값, 같은 묶음이 여러 시간대에 있어 시간대와 함께 씀 */
internal fun expandedKey(
    timeSlot: MedicationTimeSlot,
    bundle: ScheduledBundle,
): String = "${timeSlot.name}$EXPANDED_KEY_SEPARATOR${bundle.id}"

private const val EXPANDED_KEY_SEPARATOR = "/"
private const val NO_MEDICATION_TEXT = "등록한 약이 없어요"
private const val REGISTER_TEXT = "약 등록"

// 임시 - 화면정의서에 문구 없음, 문구 확정되면 교체
private const val NO_MEDICATION_ON_DAY_TEXT = "이날은 먹을 약이 없어요"

private const val ALL_TAKEN_TEXT = "다 먹었어요"
private const val EXPAND_TEXT = "전체보기"
private const val COLLAPSE_TEXT = "접기"
private const val AS_NEEDED_CHIP_TEXT = "필요할 때만"
private const val HALF_TURN = 180f

// 시간대 사이는 High fi에 값이 없어 홈 구역 사이와 같은 24
internal val TimeSlotSpacing = 24.dp

// High fi 23.6 · 19.31 · 17.16을 가까운 값으로 맞춤
internal val BundleCircleSize = 24.dp
private val MedicationCircleSize = 20.dp
private val ChipHeight = 17.dp
private val ExpandIconSize = 14.dp
private val BorderWidth = 1.dp

internal val PreviewMedicationDate = LocalDate(2026, 11, 18)

private fun previewMedication(
    id: String,
    checked: Boolean,
    asNeeded: Boolean = false,
) = ScheduledMedication(
    id = id,
    name = "가상약$id",
    dose = "1정",
    isAsNeeded = asNeeded,
    isChecked = checked,
)

/** 미리보기에 쓰는 가상 복약 체크 */
internal val PreviewDailyChecks =
    DailyMedicationChecks(
        date = PreviewMedicationDate,
        timeSlots =
            listOf(
                TimeSlotMedications(
                    MedicationTimeSlot.MORNING,
                    listOf(
                        ScheduledBundle("cold", "감기약", listOf(MedicationTiming.AFTER_MEAL), listOf(previewMedication("A", checked = true))),
                        ScheduledBundle(
                            "bp",
                            "고혈압약",
                            listOf(MedicationTiming.AFTER_MEAL),
                            listOf(previewMedication("C", checked = true), previewMedication("D", checked = false)) +
                                previewMedication("E", checked = false, asNeeded = true),
                        ),
                    ),
                ),
                TimeSlotMedications(
                    MedicationTimeSlot.AS_NEEDED,
                    listOf(ScheduledBundle("spare", "상비약", emptyList(), listOf(previewMedication("F", checked = false, asNeeded = true)))),
                ),
            ),
        progress = DailyMedicationProgress(PreviewMedicationDate, plannedCount = 3, checkedCount = 2),
        hasRegisteredMedication = true,
    )

internal val PreviewMedicationCheckActions =
    MedicationCheckActions(
        onTimeSlotTap = {},
        onBundleTap = { _, _ -> },
        onToggleExpanded = { _, _ -> },
        onMedicationTap = { _, _, _ -> },
    )

@ComponentPreviews
@Composable
private fun MedicationCheckListPreview() {
    ComponentPreviewSurface {
        MedicationCheckList(
            timeSlots = PreviewDailyChecks.timeSlots.dropLast(1),
            asNeededOnly = PreviewDailyChecks.timeSlots.last(),
            expandedBundleKeys =
                PreviewDailyChecks.timeSlots.first().let { slot -> setOf(expandedKey(slot.timeSlot, slot.bundles.last())) },
            canEdit = true,
            actions = PreviewMedicationCheckActions,
        )
    }
}
