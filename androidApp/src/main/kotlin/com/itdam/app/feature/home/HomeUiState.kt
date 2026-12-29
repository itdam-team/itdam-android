package com.itdam.app.feature.home

import com.itdam.app.domain.model.DailyMedicationChecks
import com.itdam.app.domain.model.DailyMedicationProgress
import com.itdam.app.domain.model.InputDraftKey
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.TimeSlotMedications
import com.itdam.app.domain.model.VisitCard
import com.itdam.app.domain.rule.AsNeededConfirmation
import com.itdam.app.domain.rule.VisitCardOrder
import com.itdam.app.domain.rule.VisitHeadline
import com.itdam.app.domain.rule.daysLeft
import com.itdam.app.domain.rule.isCheckEditable
import com.itdam.app.domain.rule.visitHeadline
import com.itdam.app.domain.rule.weekDatesOf
import com.itdam.app.domain.rule.weekStartOf
import com.itdam.app.domain.rule.withChanges
import com.itdam.app.feature.medication.MedicationCheckSaveEvent
import com.itdam.app.feature.medication.PendingCheck
import com.itdam.app.feature.questionnaire.LoadState
import kotlinx.datetime.LocalDate

/** 02-01 홈 화면 상태, 주간 달력 · 진료 카드 · 고른 날짜의 약 구역 · 건강 카드 바의 이름 */
internal data class HomeUiState(
    val today: LocalDate,
    val weekStart: LocalDate,
    val selectedDate: LocalDate,
    /** 지금 시각에 챙길 시간대, 오늘을 볼 때 이 시간대만 표시 */
    val currentTimeSlot: MedicationTimeSlot,
    /** 진료 카드 조회 상태, 실패하면 홈 전체에 다시 시도 */
    val loadState: LoadState = LoadState.Loading,
    val visitCards: List<VisitCard> = emptyList(),
    val visitDays: Set<LocalDate> = emptySet(),
    val loadedProgress: Map<LocalDate, DailyMedicationProgress> = emptyMap(),
    /** 보이는 주의 고리 · 진료 조회가 실패했는지, 약 구역은 [medicationLoadState]로 따로 봄 */
    val isCalendarLoadFailed: Boolean = false,
    val medicationLoadState: LoadState = LoadState.Loading,
    /** 서버에 저장된 고른 날짜의 체크 */
    val loadedChecks: DailyMedicationChecks? = null,
    /** 눌렀지만 아직 저장이 끝나지 않은 체크, [dailyChecks]에 미리 반영 */
    val pendingChecks: List<PendingCheck> = emptyList(),
    /** 저장이 끝나기 전에 다른 날짜로 옮긴 날의 체크, 저장하는 동안 그날의 고리를 누른 대로 보이는 데 씀 */
    val leftChecks: Map<LocalDate, DailyMedicationChecks> = emptyMap(),
    val expandedBundleKeys: Set<String> = emptySet(),
    val pendingConfirmations: List<AsNeededConfirmation> = emptyList(),
    val userName: String? = null,
    /** 이어서 쓸지 물을 적던 내용, 있으면 "작성하던 내용이 있어요" 팝업을 띄움 */
    val draftToResume: InputDraftKey? = null,
) {
    /** 화면에 보일 체크, 저장이 끝나지 않은 것까지 반영 */
    val dailyChecks: DailyMedicationChecks? = loadedChecks?.withChanges(pendingChecks.map { it.change })

    /** 달력에 보일 진행도, 고른 날짜와 저장이 끝나지 않은 날짜는 누른 체크와 같게 맞춤 */
    val progress: Map<LocalDate, DailyMedicationProgress>
        get() {
            val changes = pendingChecks.map { it.change }
            val left = leftChecks.mapValues { (_, checks) -> checks.withChanges(changes).progress }
            return loadedProgress + left + listOfNotNull(dailyChecks).associate { it.date to it.progress }
        }

    /** 보이는 주의 일요일부터 토요일까지 */
    val weekDates: List<LocalDate>
        get() = weekDatesOf(weekStart)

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
        get() = isCheckEditable(selectedDate, today)

    /** 시간대 제목이 있는 구역, 오늘은 지금 시간대 하나만 · 다른 날짜는 아침 · 점심 · 저녁 · 취침 전 모두 */
    val timeSlotSections: List<TimeSlotMedications>
        get() =
            dailyChecks
                ?.timeSlots
                ?.filter { it.timeSlot != MedicationTimeSlot.AS_NEEDED && (isViewingOtherDate || it.timeSlot == currentTimeSlot) }
                .orEmpty()

    /** 오늘 먹는 약은 있지만 지금 시간대에는 없을 때 그 시간대, 안내 문구에 사용 */
    val emptyTimeSlot: MedicationTimeSlot?
        get() = currentTimeSlot.takeIf { !isViewingOtherDate && !hasNoMedication && timeSlotSections.isEmpty() }

    /** 필요할 때 먹는 약만 든 묶음, 시간대 구역들 맨 아래에 묶음만 표시 */
    val asNeededOnlySection: TimeSlotMedications?
        get() = dailyChecks?.timeSlots?.firstOrNull { it.timeSlot == MedicationTimeSlot.AS_NEEDED }

    /** 그 날짜에 먹는 약이 하나도 없는지 */
    val hasNoMedication: Boolean
        get() = dailyChecks?.timeSlots.isNullOrEmpty()

    /** 등록한 약은 있지만 그 날짜에 먹는 약이 없는지, 먹기 시작한 날 전이거나 모두 끝난 뒤 */
    val hasOnlyOtherDayMedication: Boolean
        get() = hasNoMedication && dailyChecks?.hasRegisteredMedication == true

    /** 지금 띄울 02-03 팝업, 여러 묶음이면 차례로 */
    val currentConfirmation: AsNeededConfirmation?
        get() = pendingConfirmations.firstOrNull()
}

/**
 * 날짜가 바뀐 뒤의 상태, 지난 오늘을 보고 있었으면 약 구역을 새 오늘과 그 주로 옮기고 다른 날짜를 보고 있었으면 그대로 둠
 * 옮길 때는 지난 날의 약 · 펼친 묶음 · 남은 02-03 팝업을 비워 새 오늘 약을 다시 불러옴
 */
internal fun HomeUiState.movedToToday(newToday: LocalDate): HomeUiState =
    when {
        newToday == today -> {
            this
        }

        selectedDate != today -> {
            copy(today = newToday)
        }

        else -> {
            copy(
                today = newToday,
                selectedDate = newToday,
                weekStart = weekStartOf(newToday),
                loadedChecks = null,
                leftChecks = keptLeftChecks(),
                expandedBundleKeys = emptySet(),
                pendingConfirmations = emptyList(),
                medicationLoadState = if (medicationLoadState == LoadState.Loaded) LoadState.Loading else medicationLoadState,
            )
        }
    }

/** 체크 저장이 끝난 뒤의 상태, 저장했으면 응답에 온 그날의 체크와 진행도로 바꾸고 실패했으면 누르기 전으로 되돌림 */
internal fun HomeUiState.finished(event: MedicationCheckSaveEvent.Finished): HomeUiState {
    val saved = event.saved
    val stillPending = pendingChecks.filterNot { it.id in event.ids }
    val remaining =
        copy(
            pendingChecks = stillPending,
            leftChecks =
                leftChecks.filterKeys { date ->
                    stillPending.any {
                        it.change.date ==
                            date
                    }
                },
        )
    if (saved == null) return remaining
    val withProgress =
        remaining.copy(
            loadedProgress = loadedProgress + (saved.date to saved.progress),
            leftChecks = remaining.leftChecks.mapValues { (date, checks) -> if (date == saved.date) saved else checks },
        )
    return if (saved.date == selectedDate) withProgress.copy(loadedChecks = saved, medicationLoadState = LoadState.Loaded) else withProgress
}

/** 고른 날짜를 떠날 때 남길 체크, 저장이 끝나지 않은 체크가 있는 날만 남김 */
internal fun HomeUiState.keptLeftChecks(): Map<LocalDate, DailyMedicationChecks> {
    val current = loadedChecks?.takeIf { checks -> pendingChecks.any { it.change.date == checks.date } } ?: return leftChecks
    return leftChecks + (current.date to current)
}
