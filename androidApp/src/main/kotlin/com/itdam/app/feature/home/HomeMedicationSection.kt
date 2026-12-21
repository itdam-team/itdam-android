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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.itdam.app.designsystem.component.ComponentPreviewSurface
import com.itdam.app.designsystem.component.ComponentPreviews
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.component.ItdamButtonSize
import com.itdam.app.designsystem.component.ItdamButtonType
import com.itdam.app.designsystem.component.ItdamLoadError
import com.itdam.app.designsystem.component.ItdamLoadingPlaceholder
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.feature.medication.MedicationCheckActions
import com.itdam.app.feature.medication.MedicationCheckList
import com.itdam.app.feature.medication.PreviewDailyChecks
import com.itdam.app.feature.medication.PreviewMedicationCheckActions
import com.itdam.app.feature.medication.PreviewMedicationDate
import com.itdam.app.feature.medication.expandedKey
import com.itdam.app.feature.medication.weekStartOf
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

/** 등록한 약이 없을 때, 예정된 진료 없음 카드와 같은 틀 */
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

private const val TODAY_TITLE = "오늘 챙길 약"
private const val TODAY_BUTTON_TEXT = "오늘"
private const val VIEW_ALL_MEDICATIONS_TEXT = "먹는 약 전체 보기"
private const val NO_MEDICATION_TEXT = "등록한 약이 없어요"
private const val REGISTER_TEXT = "약 등록"

// 불러오는 동안 약 카드 자리를 채우는 높이, High fi 값 없음
private val LoadingHeight = 120.dp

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
        medicationLoadState = LoadState.Loaded,
        dailyChecks = PreviewDailyChecks,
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
private fun HomeMedicationSectionOtherDatePreview() {
    ComponentPreviewSurface {
        HomeMedicationSection(
            uiState = PreviewUiState.copy(selectedDate = LocalDate(2026, 11, 16), dailyChecks = null),
            actions = PreviewActions,
        )
    }
}
