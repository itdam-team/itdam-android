package com.itdam.app.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.itdam.app.designsystem.component.ComponentPreviewSurface
import com.itdam.app.designsystem.component.ComponentPreviews
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.component.ItdamButtonSize
import com.itdam.app.designsystem.component.ItdamButtonType
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamSkeleton
import com.itdam.app.designsystem.component.SkeletonAppearance
import com.itdam.app.designsystem.component.rememberSkeletonAppearance
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.rule.weekStartOf
import com.itdam.app.feature.medication.MedicationCheckActions
import com.itdam.app.feature.medication.MedicationCheckList
import com.itdam.app.feature.medication.NoMedicationContent
import com.itdam.app.feature.medication.NoMedicationOnDayText
import com.itdam.app.feature.medication.PreviewDailyChecks
import com.itdam.app.feature.medication.PreviewMedicationCheckActions
import com.itdam.app.feature.medication.PreviewMedicationDate
import com.itdam.app.feature.medication.TimeSlotSkeleton
import com.itdam.app.feature.medication.TimeSlotSpacing
import com.itdam.app.feature.medication.expandedKey
import com.itdam.app.feature.medication.text
import com.itdam.app.feature.questionnaire.LoadState
import kotlinx.datetime.LocalDate

/** 02-01 약 구역에서 사용자가 누르는 일 묶음 */
internal class HomeMedicationActions(
    val onViewAll: () -> Unit,
    val onToday: () -> Unit,
    val onRetry: () -> Unit,
    val onRegister: () -> Unit,
    val checks: MedicationCheckActions,
)

/**
 * 02-01 약 구역, 고른 날짜의 시간대별 묶음과 약마다 체크, 오늘은 지금 시각의 시간대만 표시
 * 지금 시간대에 먹을 약이 없으면 시간대 자리에 안내 문구, 필요할 때 먹는 약만 든 묶음은 그 아래에 그대로 표시
 * [skeletonAppearance]는 앞에 보이던 홈 전체의 뼈대와 함께 써서, 진료 구역이 먼저 나와도 약 구역의 뼈대가 이어서 보임
 * 오늘이 아닌 날짜를 보면 제목 자리에 그 날짜와 [오늘], 앞으로의 날짜는 보기만 됨
 */
@Composable
internal fun HomeMedicationSection(
    uiState: HomeUiState,
    actions: HomeMedicationActions,
    modifier: Modifier = Modifier,
    skeletonAppearance: SkeletonAppearance = rememberSkeletonAppearance(),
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
        Spacer(modifier = Modifier.height(TitleToCardSpacing))
        val shape = RoundedCornerShape(ItdamTheme.radius.xxl)
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(ItdamTheme.colors.bgSurface, shape)
                    .padding(
                        start = spacing.xl,
                        // 시간대 제목 줄은 누르는 영역 48이 글자보다 커서 그만큼 위 여백을 줄임
                        top = if (uiState.startsWithTimeSlotTitle) spacing.sm else spacing.xl,
                        end = spacing.xl,
                        bottom = spacing.xl,
                    ),
        ) {
            when {
                uiState.medicationLoadState == LoadState.Loading -> {
                    ItdamSkeleton(appearance = skeletonAppearance) { TimeSlotSkeleton() }
                }

                uiState.medicationLoadState == LoadState.LoadFailed -> {
                    ItdamLoadError(onRetry = actions.onRetry, modifier = Modifier.fillMaxWidth())
                }

                uiState.hasOnlyOtherDayMedication -> {
                    NoMedicationOnDayText()
                }

                uiState.hasNoMedication -> {
                    NoMedicationContent(onRegister = actions.onRegister)
                }

                else -> {
                    uiState.emptyTimeSlot?.let { slot ->
                        EmptyTimeSlotText(timeSlot = slot)
                        if (uiState.asNeededOnlySection != null) Spacer(modifier = Modifier.height(TimeSlotSpacing))
                    }
                    MedicationCheckList(
                        timeSlots = uiState.timeSlotSections,
                        asNeededOnly = uiState.asNeededOnlySection,
                        expandedBundleKeys = uiState.expandedBundleKeys,
                        canEdit = uiState.canEditChecks,
                        actions = actions.checks,
                    )
                }
            }
        }
    }
}

/** 약 카드의 첫 줄이 시간대 제목인지, 불러오는 동안의 뼈대도 제목으로 시작 */
private val HomeUiState.startsWithTimeSlotTitle: Boolean
    get() =
        when (medicationLoadState) {
            LoadState.Loading -> true
            LoadState.LoadFailed -> false
            else -> !hasOnlyOtherDayMedication && !hasNoMedication && timeSlotSections.isNotEmpty()
        }

/** 지금 시간대에 먹을 약이 없을 때의 문구, 예: "점심에 먹을 약이 없어요" */
@Composable
private fun EmptyTimeSlotText(timeSlot: MedicationTimeSlot) {
    Text(
        text = "${timeSlot.text()}$EMPTY_TIME_SLOT_SUFFIX",
        style = ItdamTheme.typography.regular16,
        color = ItdamTheme.colors.textSecondary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

private const val TODAY_TITLE = "오늘 챙길 약"
private const val EMPTY_TIME_SLOT_SUFFIX = "에 먹을 약이 없어요"
private const val TODAY_BUTTON_TEXT = "오늘"
private const val VIEW_ALL_MEDICATIONS_TEXT = "먹는 약 전체 보기"

private val PreviewActions =
    HomeMedicationActions(
        onViewAll = {},
        onToday = {},
        onRetry = {},
        onRegister = {},
        checks = PreviewMedicationCheckActions,
    )

private val PreviewUiState =
    HomeUiState(
        today = PreviewMedicationDate,
        weekStart = weekStartOf(PreviewMedicationDate),
        selectedDate = PreviewMedicationDate,
        currentTimeSlot = MedicationTimeSlot.MORNING,
        medicationLoadState = LoadState.Loaded,
        loadedChecks = PreviewDailyChecks,
        expandedBundleKeys =
            setOf(
                expandedKey(
                    MedicationTimeSlot.MORNING,
                    PreviewDailyChecks.timeSlots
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
private fun HomeMedicationSectionEmptyTimeSlotPreview() {
    ComponentPreviewSurface {
        HomeMedicationSection(uiState = PreviewUiState.copy(currentTimeSlot = MedicationTimeSlot.BEDTIME), actions = PreviewActions)
    }
}

@ComponentPreviews
@Composable
private fun HomeMedicationSectionOtherDayMedicationPreview() {
    ComponentPreviewSurface {
        HomeMedicationSection(
            uiState = PreviewUiState.copy(loadedChecks = PreviewDailyChecks.copy(timeSlots = emptyList())),
            actions = PreviewActions,
        )
    }
}

@ComponentPreviews
@Composable
private fun HomeMedicationSectionOtherDatePreview() {
    ComponentPreviewSurface {
        HomeMedicationSection(
            uiState = PreviewUiState.copy(selectedDate = LocalDate(2026, 11, 16), loadedChecks = null),
            actions = PreviewActions,
        )
    }
}
