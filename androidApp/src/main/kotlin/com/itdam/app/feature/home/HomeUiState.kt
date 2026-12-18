package com.itdam.app.feature.home

import com.itdam.app.domain.model.DailyMedicationChecks
import com.itdam.app.domain.model.DailyMedicationProgress
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.ScheduledBundle
import com.itdam.app.domain.model.TimeSlotMedications
import com.itdam.app.domain.model.VisitCard
import com.itdam.app.domain.rule.AsNeededConfirmation
import com.itdam.app.domain.rule.VisitCardOrder
import com.itdam.app.domain.rule.VisitHeadline
import com.itdam.app.domain.rule.daysLeft
import com.itdam.app.domain.rule.isCheckEditable
import com.itdam.app.domain.rule.visitHeadline
import com.itdam.app.feature.questionnaire.LoadState
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** 02-01 홈 화면 상태, 주간 달력 · 진료 카드 · 고른 날짜의 약 구역 · 건강 카드 바의 이름 */
internal data class HomeUiState(
    val today: LocalDate,
    val weekStart: LocalDate,
    val selectedDate: LocalDate,
    val loadState: LoadState = LoadState.Loading,
    val visitCards: List<VisitCard> = emptyList(),
    val visitDays: Set<LocalDate> = emptySet(),
    val progress: Map<LocalDate, DailyMedicationProgress> = emptyMap(),
    val medicationLoadState: LoadState = LoadState.Loading,
    val dailyChecks: DailyMedicationChecks? = null,
    val expandedBundleKeys: Set<String> = emptySet(),
    val pendingConfirmations: List<AsNeededConfirmation> = emptyList(),
    val isSaving: Boolean = false,
    val userName: String? = null,
) {
    /** 보이는 주의 일요일부터 토요일까지 */
    val weekDates: List<LocalDate>
        get() = (0 until DAYS_IN_WEEK).map { weekStart.plus(it, DateTimeUnit.DAY) }

    /** 진료 캐러셀 위 제목 */
    val headline: VisitHeadline
        get() = visitHeadline(visitCards, today)

    /** 캐러셀에 놓을 오늘과 앞으로의 진료, 가까운 진료부터 */
    val upcomingVisitCards: List<VisitCard>
        get() = visitCards.filter { it.daysLeft(today) >= 0 }.sortedWith(VisitCardOrder)

    /** 약 구역이 오늘이 아닌 날짜를 보고 있는지, 그 날짜와 [오늘] 버튼을 띄움 */
    val isViewingOtherDate: Boolean
        get() = selectedDate != today

    /** 동그라미 · 체크 상자를 누를 수 있는지, 앞으로의 날짜는 보기만 됨 */
    val canEditChecks: Boolean
        get() = isCheckEditable(selectedDate, today) && !isSaving

    /** 시간대 제목이 있는 구역, 아침 · 점심 · 저녁 · 취침 전 순서 */
    val timeSlotSections: List<TimeSlotMedications>
        get() = dailyChecks?.timeSlots?.filter { it.timeSlot != MedicationTimeSlot.AS_NEEDED }.orEmpty()

    /** 필요할 때 먹는 약만 든 묶음, 시간대 구역들 맨 아래에 묶음만 표시 */
    val asNeededOnlySection: TimeSlotMedications?
        get() = dailyChecks?.timeSlots?.firstOrNull { it.timeSlot == MedicationTimeSlot.AS_NEEDED }

    /** 그 날짜에 먹는 약이 하나도 없는지 */
    val hasNoMedication: Boolean
        get() = dailyChecks?.timeSlots.isNullOrEmpty()

    /** 지금 띄울 02-03 팝업, 여러 묶음이면 차례로 */
    val currentConfirmation: AsNeededConfirmation?
        get() = pendingConfirmations.firstOrNull()
}

/** 펼친 묶음을 가리키는 값, 같은 묶음이 여러 시간대에 있어 시간대와 함께 씀 */
internal fun expandedKey(
    timeSlot: MedicationTimeSlot,
    bundle: ScheduledBundle,
): String = "${timeSlot.name}$EXPANDED_KEY_SEPARATOR${bundle.id}"

/** 홈에서 화면 밖으로 알리는 일 */
internal sealed interface HomeEvent {
    /** 체크를 저장하지 못함, 「저장하지 못했어요」 토스트 */
    data object SaveFailed : HomeEvent
}

internal const val DAYS_IN_WEEK = 7
private const val EXPANDED_KEY_SEPARATOR = "/"
