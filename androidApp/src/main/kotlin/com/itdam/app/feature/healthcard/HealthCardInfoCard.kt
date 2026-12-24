package com.itdam.app.feature.healthcard

import androidx.compose.foundation.background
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.itdam.app.R
import com.itdam.app.designsystem.component.ComponentPreviewSurface
import com.itdam.app.designsystem.component.ComponentPreviews
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamStatusTag
import com.itdam.app.designsystem.theme.ItdamPalette
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.AboBloodType
import com.itdam.app.domain.model.BasicInfo
import com.itdam.app.domain.model.Gender
import com.itdam.app.domain.model.HealthCard
import com.itdam.app.domain.model.HealthCardEntryState
import com.itdam.app.domain.model.HealthCardSection
import com.itdam.app.domain.model.HealthCardSharingItem
import com.itdam.app.domain.model.MedicalHistoryItem
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.model.RecordPeriod
import com.itdam.app.domain.model.RhType
import com.itdam.app.feature.home.homeShadow
import com.itdam.app.feature.home.monthDayText
import com.itdam.app.feature.questionnaire.LoadState
import kotlinx.datetime.LocalDate

/**
 * 기본 정보와 문진 요약, 먹는 약을 담은 흰 카드, 오른쪽 위 연필은 [onEdit]
 * 구역 순서는 High fi를 따르고, QR에서 끈 구역도 본인에게는 내용을 그대로 보여 주며 제목 옆에 "비공개"만 붙임
 */
@Composable
internal fun HealthCardInfoCard(
    card: HealthCard,
    uiState: HealthCardUiState,
    onEdit: () -> Unit,
    onToggleExpanded: (HealthCardSharingItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ItdamTheme.spacing
    val shape = RoundedCornerShape(ItdamTheme.radius.xxl)
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .homeShadow(shape)
                .background(ItdamTheme.colors.bgSurface, shape)
                // High fi 안쪽 여백 24를 xl로 맞춤
                .padding(spacing.xl),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        BasicInfoRow(
            basicInfo = card.basicInfo,
            isBloodTypePrivate = uiState.isPrivate(HealthCardSharingItem.BLOOD_TYPE),
            onEdit = onEdit,
        )
        SectionBlock(item = HealthCardSharingItem.DISEASES, state = card.diseases.state, uiState = uiState) {
            HealthCardChips(texts = card.diseases.items)
        }
        SectionBlock(item = HealthCardSharingItem.DRUG_REACTIONS, state = card.drugReactions.state, uiState = uiState) {
            HealthCardChips(
                texts = card.drugReactionTexts,
                expanded = HealthCardSharingItem.DRUG_REACTIONS in uiState.expandedItems,
                onToggleExpanded = { onToggleExpanded(HealthCardSharingItem.DRUG_REACTIONS) },
            )
        }
        SectionBlock(item = HealthCardSharingItem.MEDICAL_HISTORY, state = card.medicalHistory.state, uiState = uiState) {
            HealthCardChips(texts = card.medicalHistory.items.map { it.text })
        }
        SectionBlock(item = HealthCardSharingItem.MEDICATIONS, state = card.medications.state, uiState = uiState) {
            HealthCardChips(
                texts = card.medications.items,
                expanded = HealthCardSharingItem.MEDICATIONS in uiState.expandedItems,
                onToggleExpanded = { onToggleExpanded(HealthCardSharingItem.MEDICATIONS) },
            )
        }
        Text(
            text = "$SELF_ENTERED · ${card.lastModifiedOn.monthDayText()} $MODIFIED",
            style = ItdamTheme.typography.regular12,
            color = ItdamTheme.colors.textTertiary,
        )
    }
}

/** 생년월일 · 성별 · 혈액형 한 줄과 편집 연필, 혈액형을 QR에서 끄면 옆에 "비공개" */
@Composable
private fun BasicInfoRow(
    basicInfo: BasicInfo,
    isBloodTypePrivate: Boolean,
    onEdit: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TitleWithPrivateTag(text = basicInfo.summary, isPrivate = isBloodTypePrivate, modifier = Modifier.weight(FILL_REMAINING_WEIGHT))
        Box(
            // 보이는 칸은 High fi 20, 누르는 영역은 Compose가 터치를 최소 48까지 넓혀 받음
            modifier = Modifier.size(EditIconSize).clickable(role = Role.Button, onClick = onEdit),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_edit),
                contentDescription = EDIT_DESCRIPTION,
                tint = EditIconColor,
                modifier = Modifier.size(EditIconSize),
            )
        }
    }
}

/** 구역 하나, 제목 아래에 적은 내용이나 "없음" · "입력 안 함" 칩 */
@Composable
private fun SectionBlock(
    item: HealthCardSharingItem,
    state: HealthCardEntryState,
    uiState: HealthCardUiState,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xs)) {
        TitleWithPrivateTag(text = item.label, isPrivate = uiState.isPrivate(item), modifier = Modifier.semantics { heading() })
        when (state) {
            HealthCardEntryState.ENTERED -> content()
            HealthCardEntryState.NONE -> HealthCardChip(text = NONE, filled = true)
            HealthCardEntryState.NOT_ENTERED -> HealthCardChip(text = NOT_ENTERED, filled = true)
        }
    }
}

/** 작은 회색 글과 "비공개" 표시, 넘치면 아랫줄로 내림 */
@Composable
private fun TitleWithPrivateTag(
    text: String,
    isPrivate: Boolean,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = text, style = ItdamTheme.typography.medium12, color = ItdamTheme.colors.textTertiary)
        if (isPrivate) ItdamStatusTag(text = PRIVATE)
    }
}

/** "1958.03.02 남 RH+ A형", 혈액형을 비워 두었으면 그 부분은 뺌 */
private val BasicInfo.summary: String
    get() = listOfNotNull(birthDate.dotText(), gender.label, rhType?.label, aboBloodType?.label).joinToString(" ")

/** 이름을 적은 약과 "이름 모르는 약 n" */
private val HealthCard.drugReactionTexts: List<String>
    get() = drugReactions.items + listOfNotNull("$UNNAMED_DRUG $unnamedDrugReactionCount".takeIf { unnamedDrugReactionCount > 0 })

private val EditIconSize = 20.dp

// High fi 연필 #A3A3A3, 맞는 색 역할이 없어 원색을 씀
private val EditIconColor = ItdamPalette.gray400

private const val EDIT_DESCRIPTION = "편집"
private const val NONE = "없음"
private const val NOT_ENTERED = "입력 안 함"
private const val PRIVATE = "비공개"
private const val UNNAMED_DRUG = "이름 모르는 약"
private const val SELF_ENTERED = "본인이 입력한 내용 · 의료진 미확인"
private const val MODIFIED = "수정"

internal val PreviewHealthCard =
    HealthCard(
        basicInfo =
            BasicInfo(
                name = "홍길동",
                birthDate = LocalDate(1958, 3, 2),
                gender = Gender.MALE,
                aboBloodType = AboBloodType.A,
                rhType = RhType.POSITIVE,
            ),
        diseases = HealthCardSection(HealthCardEntryState.ENTERED, listOf("고혈압", "당뇨병")),
        drugReactions = HealthCardSection(HealthCardEntryState.NOT_ENTERED),
        unnamedDrugReactionCount = 0,
        medicalHistory = HealthCardSection(HealthCardEntryState.ENTERED, listOf(MedicalHistoryItem("스텐트", RecordPeriod.Year(2021)))),
        medications = HealthCardSection(HealthCardEntryState.ENTERED, List(size = 9) { "가상약${it}정" }),
        lastModifiedOn = LocalDate(2026, 11, 20),
    )

internal val PreviewHealthCardUiState =
    HealthCardUiState(
        loadState = LoadState.Loaded,
        card = PreviewHealthCard,
        visibleItems = HealthCardSharingItem.entries.toSet() - HealthCardSharingItem.MEDICAL_HISTORY,
        answeredCount = 3,
        firstUnansweredItem = QuestionnaireItem.DRUG_REACTION,
    )

@ComponentPreviews
@Composable
private fun HealthCardInfoCardPreview() {
    ComponentPreviewSurface {
        HealthCardInfoCard(card = PreviewHealthCard, uiState = PreviewHealthCardUiState, onEdit = {}, onToggleExpanded = {})
    }
}
