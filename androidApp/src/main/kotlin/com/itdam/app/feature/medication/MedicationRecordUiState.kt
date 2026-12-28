package com.itdam.app.feature.medication

import com.itdam.app.domain.model.DailyMedicationChecks
import com.itdam.app.domain.model.DailyMedicationProgress
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.TimeSlotMedications
import com.itdam.app.domain.rule.AsNeededConfirmation
import com.itdam.app.domain.rule.isCheckEditable
import com.itdam.app.domain.rule.monthWeeksOf
import com.itdam.app.domain.rule.weekDatesOf
import com.itdam.app.domain.rule.weekStartOf
import com.itdam.app.domain.rule.withChanges
import com.itdam.app.feature.questionnaire.LoadState
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.yearMonth

/** 04-01 복약 기록 화면 상태, 주간 띠나 펼친 월간 달력 · 고른 날짜의 복약 체크 */
internal data class MedicationRecordUiState(
    val today: LocalDate,
    val weekStart: LocalDate,
    val selectedDate: LocalDate,
    /** 펼친 월간 달력이 보여 주는 달, 접혀 있으면 null */
    val expandedMonth: YearMonth? = null,
    val visitDays: Set<LocalDate> = emptySet(),
    val loadedProgress: Map<LocalDate, DailyMedicationProgress> = emptyMap(),
    /** 보이는 기간의 고리 · 진료 조회가 실패했는지, 고른 날짜의 기록은 [loadState]로 따로 봄 */
    val isCalendarLoadFailed: Boolean = false,
    val loadState: LoadState = LoadState.Loading,
    /** 서버에 저장된 고른 날짜의 체크 */
    val loadedChecks: DailyMedicationChecks? = null,
    /** 눌렀지만 아직 저장이 끝나지 않은 체크, [dailyChecks]에 미리 반영 */
    val pendingChecks: List<PendingCheck> = emptyList(),
    /** 저장이 끝나기 전에 다른 날짜로 옮긴 날의 체크, 저장하는 동안 그날의 고리를 누른 대로 보이는 데 씀 */
    val leftChecks: Map<LocalDate, DailyMedicationChecks> = emptyMap(),
    val expandedBundleKeys: Set<String> = emptySet(),
    val pendingConfirmations: List<AsNeededConfirmation> = emptyList(),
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

    /** 주간 띠에 보이는 일요일부터 토요일까지 */
    val weekDates: List<LocalDate>
        get() = weekDatesOf(weekStart)

    /** 펼친 월간 달력의 주 목록, 접혀 있으면 빈 목록 */
    val monthWeeks: List<List<LocalDate>>
        get() = expandedMonth?.let(::monthWeeksOf).orEmpty()

    /** 달력에 보이는 날짜의 처음과 끝, 진행도와 진료 있는 날을 이 기간만큼 조회 */
    val visibleDates: ClosedRange<LocalDate>
        get() = monthWeeks.flatten().ifEmpty { weekDates }.let { it.first()..it.last() }

    /**
     * 기록 위에 고른 날짜와 [오늘] 버튼을 띄울지
     * 오늘이 아닌 날짜를 볼 때와, 주나 달을 넘겨 고른 날짜가 달력에서 보이지 않을 때
     */
    val showsSelectedDate: Boolean
        get() = selectedDate != today || selectedDate !in visibleDates

    /** 동그라미 · 체크 상자를 누를 수 있는지, 앞으로의 날짜는 보기만 됨 */
    val canEditChecks: Boolean
        get() = isCheckEditable(selectedDate, today)

    /** 시간대 제목이 있는 구역, 아침 · 점심 · 저녁 · 취침 전 순서 */
    val timeSlotSections: List<TimeSlotMedications>
        get() = dailyChecks?.timeSlots?.filter { it.timeSlot != MedicationTimeSlot.AS_NEEDED }.orEmpty()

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
 * 날짜가 바뀐 뒤의 상태, 지난 오늘을 보고 있었으면 새 오늘과 그 주 · 달로 옮기고 다른 날짜를 보고 있었으면 그대로 둠
 * 옮길 때는 지난 날의 기록 · 펼친 묶음 · 남은 02-03 팝업을 비워 새 오늘 기록을 다시 불러옴
 */
internal fun MedicationRecordUiState.movedToToday(newToday: LocalDate): MedicationRecordUiState =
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
                expandedMonth = expandedMonth?.let { newToday.yearMonth },
                loadedChecks = null,
                leftChecks = keptLeftChecks(),
                expandedBundleKeys = emptySet(),
                pendingConfirmations = emptyList(),
                loadState = if (loadState == LoadState.Loaded) LoadState.Loading else loadState,
            )
        }
    }

/** 체크 저장이 끝난 뒤의 상태, 저장했으면 응답에 온 그날의 체크와 진행도로 바꾸고 실패했으면 누르기 전으로 되돌림 */
internal fun MedicationRecordUiState.finished(event: MedicationCheckSaveEvent.Finished): MedicationRecordUiState {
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
    return if (saved.date == selectedDate) withProgress.copy(loadedChecks = saved, loadState = LoadState.Loaded) else withProgress
}

/** 고른 날짜를 떠날 때 남길 체크, 저장이 끝나지 않은 체크가 있는 날만 남김 */
internal fun MedicationRecordUiState.keptLeftChecks(): Map<LocalDate, DailyMedicationChecks> {
    val current = loadedChecks?.takeIf { checks -> pendingChecks.any { it.change.date == checks.date } } ?: return leftChecks
    return leftChecks + (current.date to current)
}
