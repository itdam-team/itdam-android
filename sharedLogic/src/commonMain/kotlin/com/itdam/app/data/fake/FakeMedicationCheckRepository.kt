package com.itdam.app.data.fake

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.core.time.today
import com.itdam.app.domain.model.DailyMedicationChecks
import com.itdam.app.domain.model.DailyMedicationProgress
import com.itdam.app.domain.model.MedicationCheckKey
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.MedicationTiming
import com.itdam.app.domain.model.ScheduledBundle
import com.itdam.app.domain.model.ScheduledMedication
import com.itdam.app.domain.model.TimeSlotMedications
import com.itdam.app.domain.repository.MedicationCheckRepository
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * 가짜 복약 체크 저장소, 복약 화면(#10) 전에도 홈 약 구역과 진행도 고리를 볼 수 있도록 오늘 기준 가상 묶음 세 개로 시작
 * 지난 일주일은 체크해 둔 상태로 시작하고, 그저께는 아침만 체크해 일부만 먹은 날을 보여 줌
 * 묶음 이름은 화면정의서 02-01 그림의 예시 값, 약 이름은 실제 약이 아닌 가상 이름
 * 임시 - 복약 API 명세 확정되면 실제 저장소로 교체
 */
public class FakeMedicationCheckRepository(
    private val timeProvider: TimeProvider,
) : MedicationCheckRepository {
    private val today: LocalDate by lazy { timeProvider.today() }
    private val checked: MutableSet<Pair<LocalDate, MedicationCheckKey>> by lazy { seedChecks(today) }

    override suspend fun getDailyChecks(date: LocalDate): ApiResult<DailyMedicationChecks> =
        ApiResult.Success(DailyMedicationChecks(date = date, timeSlots = timeSlotsOn(date)))

    override suspend fun getProgress(
        from: LocalDate,
        to: LocalDate,
    ): ApiResult<List<DailyMedicationProgress>> =
        ApiResult.Success(
            generateSequence(from) { it.plus(1, DateTimeUnit.DAY) }
                .takeWhile { it <= to }
                .map { date -> progressOn(date) }
                .toList(),
        )

    override suspend fun setChecked(
        date: LocalDate,
        keys: List<MedicationCheckKey>,
        checked: Boolean,
    ): ApiResult<Unit> {
        val entries = keys.map { date to it }
        if (checked) this.checked.addAll(entries) else this.checked.removeAll(entries.toSet())
        return ApiResult.Success(Unit)
    }

    private fun timeSlotsOn(date: LocalDate): List<TimeSlotMedications> =
        MedicationTimeSlot.entries.mapNotNull { slot ->
            val bundles =
                plannedBundles(today)
                    .filter { it.isTakenOn(date) }
                    .mapNotNull { bundle -> bundle.scheduledOn(date, slot) }
            if (bundles.isEmpty()) null else TimeSlotMedications(timeSlot = slot, bundles = bundles)
        }

    private fun PlannedBundle.scheduledOn(
        date: LocalDate,
        slot: MedicationTimeSlot,
    ): ScheduledBundle? {
        val medications = slots[slot] ?: return null
        return ScheduledBundle(
            id = id,
            name = name,
            medications =
                medications.map { medication ->
                    ScheduledMedication(
                        id = medication.id,
                        name = medication.name,
                        dose = medication.dose,
                        timing = medication.timing,
                        isAsNeeded = medication.isAsNeeded,
                        isChecked = (date to MedicationCheckKey(slot, id, medication.id)) in checked,
                    )
                },
        )
    }

    // 서버가 계산하는 값, 필요할 때 먹는 약은 세지 않음
    private fun progressOn(date: LocalDate): DailyMedicationProgress {
        val dailyKeys = dailyKeysOn(today, date)
        return DailyMedicationProgress(
            date = date,
            plannedCount = dailyKeys.size,
            checkedCount = dailyKeys.count { (date to it) in checked },
        )
    }
}

/** 가짜 서버가 들고 있는 묶음, 먹기 시작한 날과 끝나는 날(없으면 계속)과 시간대별 약 */
private data class PlannedBundle(
    val id: String,
    val name: String,
    val startDate: LocalDate,
    val endDate: LocalDate?,
    val slots: Map<MedicationTimeSlot, List<PlannedMedication>>,
) {
    fun isTakenOn(date: LocalDate): Boolean = date >= startDate && (endDate == null || date <= endDate)
}

private data class PlannedMedication(
    val id: String,
    val name: String,
    val dose: String,
    val timing: MedicationTiming,
    val isAsNeeded: Boolean = false,
)

private fun plannedBundles(today: LocalDate): List<PlannedBundle> {
    val coldMedications =
        listOf(
            PlannedMedication(id = "cold-a", name = "가상약A정", dose = ONE_TABLET, timing = MedicationTiming.BEFORE_MEAL),
            PlannedMedication(id = "cold-b", name = "가상약B정", dose = ONE_TABLET, timing = MedicationTiming.BEFORE_MEAL),
        )
    return listOf(
        PlannedBundle(
            id = "sample-check-bundle-1",
            name = "감기약",
            startDate = today.minus(COLD_STARTED_DAYS_AGO, DateTimeUnit.DAY),
            endDate = today.plus(COLD_ENDS_DAYS_LATER, DateTimeUnit.DAY),
            slots =
                mapOf(
                    MedicationTimeSlot.MORNING to coldMedications,
                    MedicationTimeSlot.LUNCH to coldMedications,
                    MedicationTimeSlot.DINNER to coldMedications,
                ),
        ),
        PlannedBundle(
            id = "sample-check-bundle-2",
            name = "고혈압약",
            startDate = today.minus(BLOOD_PRESSURE_STARTED_DAYS_AGO, DateTimeUnit.DAY),
            endDate = null,
            slots =
                mapOf(
                    MedicationTimeSlot.MORNING to
                        listOf(
                            PlannedMedication(id = "bp-c", name = "가상약C정", dose = ONE_TABLET, timing = MedicationTiming.AFTER_MEAL),
                            PlannedMedication(id = "bp-d", name = "가상약D정", dose = ONE_TABLET, timing = MedicationTiming.AFTER_MEAL),
                            PlannedMedication(
                                id = "bp-fever",
                                name = "예시해열정",
                                dose = ONE_TABLET,
                                timing = MedicationTiming.AFTER_MEAL,
                                isAsNeeded = true,
                            ),
                        ),
                ),
        ),
        PlannedBundle(
            id = "sample-check-bundle-3",
            name = "상비약",
            startDate = today.minus(SPARE_STARTED_DAYS_AGO, DateTimeUnit.DAY),
            endDate = null,
            slots =
                mapOf(
                    MedicationTimeSlot.AS_NEEDED to
                        listOf(
                            PlannedMedication(
                                id = "spare-pain",
                                name = "예시진통정",
                                dose = ONE_TABLET,
                                timing = MedicationTiming.ANY_TIME,
                                isAsNeeded = true,
                            ),
                        ),
                ),
        ),
    )
}

// 그날 먹을 약(필요할 때 먹는 약 제외)의 자리 목록
private fun dailyKeysOn(
    today: LocalDate,
    date: LocalDate,
): List<MedicationCheckKey> =
    plannedBundles(today)
        .filter { it.isTakenOn(date) }
        .flatMap { bundle ->
            bundle.slots.flatMap { (slot, medications) ->
                medications.filterNot { it.isAsNeeded }.map { MedicationCheckKey(slot, bundle.id, it.id) }
            }
        }

private fun seedChecks(today: LocalDate): MutableSet<Pair<LocalDate, MedicationCheckKey>> {
    val partlyTakenDay = today.minus(PARTLY_TAKEN_DAYS_AGO, DateTimeUnit.DAY)
    return (1..SEEDED_PAST_DAYS)
        .map { today.minus(it, DateTimeUnit.DAY) }
        .flatMap { date ->
            dailyKeysOn(today, date)
                .filter { date != partlyTakenDay || it.timeSlot == MedicationTimeSlot.MORNING }
                .map { date to it }
        }.toMutableSet()
}

private const val ONE_TABLET = "1정"
private const val COLD_STARTED_DAYS_AGO = 3
private const val COLD_ENDS_DAYS_LATER = 3
private const val BLOOD_PRESSURE_STARTED_DAYS_AGO = 30
private const val SPARE_STARTED_DAYS_AGO = 10
private const val SEEDED_PAST_DAYS = 7
private const val PARTLY_TAKEN_DAYS_AGO = 2
