package com.itdam.app.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.component.ItdamButtonSize
import com.itdam.app.designsystem.component.ItdamButtonType
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamLoadingPlaceholder
import com.itdam.app.designsystem.component.MinTouchSize
import com.itdam.app.designsystem.theme.ItdamPalette
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.DailyMedicationChecks
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.MedicationTiming
import com.itdam.app.domain.model.ScheduledBundle
import com.itdam.app.domain.model.ScheduledMedication
import com.itdam.app.domain.model.TimeSlotMedications
import com.itdam.app.domain.rule.isChecked
import com.itdam.app.feature.questionnaire.LoadState
import kotlinx.datetime.LocalDate

/** 02-01 약 구역에서 사용자가 누르는 일 묶음 */
internal class HomeMedicationActions(
    val onViewAll: () -> Unit,
    val onToday: () -> Unit,
    val onRetry: () -> Unit,
    val onRegister: () -> Unit,
    val onTimeSlotTap: (TimeSlotMedications) -> Unit,
    val onBundleTap: (MedicationTimeSlot, ScheduledBundle) -> Unit,
    val onToggleExpanded: (MedicationTimeSlot, ScheduledBundle) -> Unit,
    val onMedicationTap: (MedicationTimeSlot, ScheduledBundle, ScheduledMedication) -> Unit,
)

/**
 * 02-01 약 구역, 고른 날짜의 시간대별 묶음과 약마다 체크
 * 오늘이 아닌 날짜를 보면 제목 자리에 그 날짜와 [오늘], 앞으로의 날짜는 보기만 됨
 */
@Composable
internal fun HomeMedicationSection(
    uiState: HomeUiState,
    actions: HomeMedicationActions,
    modifier: Modifier = Modifier,
) {
    val spacing = ItdamTheme.spacing
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = spacing.xl)) {
        HomeSectionHeader(
            title = if (uiState.isViewingOtherDate) uiState.selectedDate.fullDayText() else TODAY_TITLE,
            linkText = VIEW_ALL_MEDICATIONS_TEXT,
            onLinkClick = actions.onViewAll,
            titleTrailing =
                if (uiState.isViewingOtherDate) {
                    {
                        ItdamButton(
                            text = TODAY_BUTTON_TEXT,
                            onClick = actions.onToday,
                            type = ItdamButtonType.Secondary,
                            size = ItdamButtonSize.Small,
                        )
                    }
                } else {
                    null
                },
        )
        Spacer(modifier = Modifier.height(spacing.lg))
        val shape = RoundedCornerShape(ItdamTheme.radius.xxl)
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(ItdamTheme.colors.bgSurface, shape)
                    .padding(spacing.xl),
        ) {
            when {
                uiState.medicationLoadState == LoadState.Loading -> {
                    ItdamLoadingPlaceholder(modifier = Modifier.fillMaxWidth().height(LoadingHeight))
                }

                uiState.medicationLoadState == LoadState.LoadFailed -> {
                    ItdamLoadError(onRetry = actions.onRetry, modifier = Modifier.fillMaxWidth())
                }

                uiState.hasNoMedication -> {
                    NoMedication(onRegister = actions.onRegister)
                }

                else -> {
                    MedicationList(uiState = uiState, actions = actions)
                }
            }
        }
    }
}

/** 등록한 약이 없을 때, 예정된 진료 없음 카드와 같은 틀 (2026-12-17 사용자 결정) */
@Composable
private fun NoMedication(onRegister: () -> Unit) {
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
            containerColor = ItdamTheme.colors.bgInverse,
            onClick = onRegister,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun MedicationList(
    uiState: HomeUiState,
    actions: HomeMedicationActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(TimeSlotSpacing)) {
        uiState.timeSlotSections.forEach { slot ->
            TimeSlotGroup(slot = slot, uiState = uiState, actions = actions)
        }
        // 필요할 때 먹는 약만 든 묶음은 시간대 제목 없이 맨 아래에 묶음만 표시
        uiState.asNeededOnlySection?.let { slot ->
            BundleList(slot = slot, uiState = uiState, actions = actions)
        }
    }
}

@Composable
private fun TimeSlotGroup(
    slot: TimeSlotMedications,
    uiState: HomeUiState,
    actions: HomeMedicationActions,
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = slot.timeSlot.text(),
                style = ItdamTheme.typography.medium16,
                color = ItdamTheme.colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            // 『다 먹었어요』와 동그라미를 함께 누름, 화면정의서의 [전체선택] 자리 (2026-12-16 사용자 결정)
            Row(
                modifier =
                    Modifier
                        .heightIn(min = MinTouchSize)
                        .toggleable(
                            value = slot.isChecked,
                            enabled = uiState.canEditChecks,
                            role = Role.Checkbox,
                            onValueChange = { actions.onTimeSlotTap(slot) },
                        ),
                horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = ALL_TAKEN_TEXT, style = ItdamTheme.typography.medium16, color = ItdamTheme.colors.textPrimary)
                CheckCircle(checked = slot.isChecked, size = BundleCircleSize)
            }
        }
        Spacer(modifier = Modifier.height(ItdamTheme.spacing.md))
        BundleList(slot = slot, uiState = uiState, actions = actions)
    }
}

@Composable
private fun BundleList(
    slot: TimeSlotMedications,
    uiState: HomeUiState,
    actions: HomeMedicationActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md)) {
        slot.bundles.forEach { bundle ->
            BundleItem(
                timeSlot = slot.timeSlot,
                bundle = bundle,
                isExpanded = expandedKey(slot.timeSlot, bundle) in uiState.expandedBundleKeys,
                canEdit = uiState.canEditChecks,
                actions = actions,
            )
        }
    }
}

/** 묶음 한 줄, 접히면 테두리 줄이고 펼치면 회색 상자 안에 약마다 체크 */
@Composable
private fun BundleItem(
    timeSlot: MedicationTimeSlot,
    bundle: ScheduledBundle,
    isExpanded: Boolean,
    canEdit: Boolean,
    actions: HomeMedicationActions,
) {
    val colors = ItdamTheme.colors
    val spacing = ItdamTheme.spacing
    val shape = RoundedCornerShape(ItdamTheme.radius.xl)
    val container =
        if (isExpanded) {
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
                        .toggleable(
                            value = bundle.isChecked,
                            enabled = canEdit,
                            role = Role.Checkbox,
                            onValueChange = { actions.onBundleTap(timeSlot, bundle) },
                        ),
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CheckCircle(checked = bundle.isChecked, size = BundleCircleSize)
                // 이름과 용법 칩이 한 줄에 다 들어가지 않으면 칩을 이름 아래로 내림 (2026-12-17 사용자 결정)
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
            ExpandButton(isExpanded = isExpanded, onClick = { actions.onToggleExpanded(timeSlot, bundle) })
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

/** 펼친 묶음의 약 한 줄, 이름과 한 번에 먹는 양 (2026-12-16 사용자 결정) */
@Composable
private fun MedicationRow(
    medication: ScheduledMedication,
    canEdit: Boolean,
    onTap: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = MinTouchSize)
                .toggleable(value = medication.isChecked, enabled = canEdit, role = Role.Checkbox, onValueChange = { onTap() }),
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CheckCircle(checked = medication.isChecked, size = MedicationCircleSize)
        Text(
            text = "${medication.name} ${medication.dose}",
            style = ItdamTheme.typography.medium14,
            color = ItdamTheme.colors.textPrimary,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (medication.isAsNeeded) SmallChip(text = AS_NEEDED_CHIP_TEXT, isAsNeeded = true)
    }
}

/** 『전체보기 ∨』 · 『접기 ∧』 (2026-12-16 사용자 결정) */
@Composable
private fun ExpandButton(
    isExpanded: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .heightIn(min = MinTouchSize)
                .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier =
                Modifier
                    .background(ItdamTheme.colors.bgCanvas, RoundedCornerShape(ItdamTheme.radius.xs))
                    .padding(horizontal = ItdamTheme.spacing.sm, vertical = ItdamTheme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (isExpanded) COLLAPSE_TEXT else EXPAND_TEXT,
                style = ItdamTheme.typography.medium10,
                color = ItdamTheme.colors.textSecondary,
            )
            Icon(
                painter = painterResource(R.drawable.ic_expand),
                contentDescription = null,
                tint = ItdamTheme.colors.iconSecondary,
                modifier = Modifier.size(ExpandIconSize).rotate(if (isExpanded) HALF_TURN else 0f),
            )
        }
    }
}

/** 용법 칩(옅은 파랑) · 『필요할 때만』 칩(회색) */
@Composable
private fun SmallChip(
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

/** 체크 동그라미, 체크면 파랑 바탕에 흰 체크 · 아니면 회색 테두리 빈 동그라미 */
@Composable
private fun CheckCircle(
    checked: Boolean,
    size: Dp,
) {
    val colors = ItdamTheme.colors
    Box(
        modifier =
            Modifier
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

private fun MedicationTimeSlot.text(): String =
    when (this) {
        MedicationTimeSlot.MORNING -> MORNING_TEXT
        MedicationTimeSlot.LUNCH -> LUNCH_TEXT
        MedicationTimeSlot.DINNER -> DINNER_TEXT
        MedicationTimeSlot.BEDTIME -> BEDTIME_TEXT
        MedicationTimeSlot.AS_NEEDED -> AS_NEEDED_TEXT
    }

private fun MedicationTiming.text(): String =
    when (this) {
        MedicationTiming.BEFORE_MEAL -> BEFORE_MEAL_TEXT
        MedicationTiming.AFTER_MEAL -> AFTER_MEAL_TEXT
        MedicationTiming.WITH_MEAL -> WITH_MEAL_TEXT
        MedicationTiming.ANY_TIME -> ANY_TIME_TEXT
    }

private const val TODAY_TITLE = "오늘 챙길 약"
private const val MORNING_TEXT = "아침"
private const val LUNCH_TEXT = "점심"
private const val DINNER_TEXT = "저녁"
private const val BEDTIME_TEXT = "취침 전"
private const val AS_NEEDED_TEXT = "필요할 때"
private const val BEFORE_MEAL_TEXT = "식전"
private const val AFTER_MEAL_TEXT = "식후"
private const val WITH_MEAL_TEXT = "식중"
private const val ANY_TIME_TEXT = "식사무관"
private const val TODAY_BUTTON_TEXT = "오늘"
private const val VIEW_ALL_MEDICATIONS_TEXT = "먹는 약 전체 보기"
private const val NO_MEDICATION_TEXT = "등록한 약이 없어요"
private const val REGISTER_TEXT = "약 등록"
private const val ALL_TAKEN_TEXT = "다 먹었어요"
private const val EXPAND_TEXT = "전체보기"
private const val COLLAPSE_TEXT = "접기"
private const val AS_NEEDED_CHIP_TEXT = "필요할 때만"
private const val HALF_TURN = 180f

// 시간대 사이는 High fi에 값이 없어 홈 구역 사이와 같은 24 (2026-12-17 사용자 결정)
private val TimeSlotSpacing = 24.dp

// High fi 23.6 · 19.31 · 17.16을 가까운 값으로 맞춤 (2026-12-17 사용자 결정)
private val BundleCircleSize = 24.dp
private val MedicationCircleSize = 20.dp
private val ChipHeight = 17.dp
private val ExpandIconSize = 14.dp
private val BorderWidth = 1.dp

// 불러오는 동안 약 카드 자리를 채우는 높이, High fi 값 없음
private val LoadingHeight = 120.dp

private val PreviewDate = LocalDate(2026, 11, 18)

private fun previewMedication(
    id: String,
    checked: Boolean,
    asNeeded: Boolean = false,
) = ScheduledMedication(
    id = id,
    name = "가상약$id",
    dose = "1정",
    timing = MedicationTiming.AFTER_MEAL,
    isAsNeeded = asNeeded,
    isChecked = checked,
)

private val PreviewChecks =
    DailyMedicationChecks(
        date = PreviewDate,
        timeSlots =
            listOf(
                TimeSlotMedications(
                    MedicationTimeSlot.MORNING,
                    listOf(
                        ScheduledBundle("cold", "감기약", listOf(previewMedication("A", checked = true))),
                        ScheduledBundle(
                            "bp",
                            "고혈압약",
                            listOf(previewMedication("C", checked = true), previewMedication("D", checked = false)) +
                                previewMedication("E", checked = false, asNeeded = true),
                        ),
                    ),
                ),
                TimeSlotMedications(
                    MedicationTimeSlot.AS_NEEDED,
                    listOf(ScheduledBundle("spare", "상비약", listOf(previewMedication("F", checked = false, asNeeded = true)))),
                ),
            ),
    )

private val PreviewActions =
    HomeMedicationActions(
        onViewAll = {},
        onToday = {},
        onRetry = {},
        onRegister = {},
        onTimeSlotTap = {},
        onBundleTap = { _, _ -> },
        onToggleExpanded = { _, _ -> },
        onMedicationTap = { _, _, _ -> },
    )

private val PreviewUiState =
    HomeUiState(
        today = PreviewDate,
        weekStart = weekStartOf(PreviewDate),
        selectedDate = PreviewDate,
        medicationLoadState = LoadState.Loaded,
        dailyChecks = PreviewChecks,
        expandedBundleKeys =
            setOf(
                expandedKey(
                    MedicationTimeSlot.MORNING,
                    PreviewChecks.timeSlots
                        .first()
                        .bundles
                        .last(),
                ),
            ),
    )

@ComponentPreviews
@Composable
private fun HomeMedicationSectionPreview() {
    ComponentPreviewSurface {
        HomeMedicationSection(uiState = PreviewUiState, actions = PreviewActions)
    }
}

@ComponentPreviews
@Composable
private fun HomeMedicationSectionOtherDatePreview() {
    ComponentPreviewSurface {
        HomeMedicationSection(
            uiState = PreviewUiState.copy(selectedDate = LocalDate(2026, 11, 16), dailyChecks = null),
            actions = PreviewActions,
        )
    }
}
