package com.itdam.app.data.fake

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.DailyMedicationChecks
import com.itdam.app.domain.model.DailyMedicationProgress
import com.itdam.app.domain.model.Medication
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationCheckKey
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.ScheduledBundle
import com.itdam.app.domain.model.ScheduledMedication
import com.itdam.app.domain.model.TimeSlotMedications
import com.itdam.app.domain.repository.MedicationCheckRepository
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * mock 저장소를 쓸 때의 복약 체크, [FakeMedicationStore]의 묶음으로 날짜마다 먹을 약을 만들고 체크는 메모리에만 둠
 * 고치거나 지운 묶음도 그 전 날짜에는 고치기 전 내용으로 나옴
 * 지난 일주일은 체크해 둔 상태로 시작하고, 그저께는 아침만 체크해 일부만 먹은 날을 보여 줌
 */
public class FakeMedicationCheckRepository(
    private val store: FakeMedicationStore,
) : MedicationCheckRepository,
    ResettableFakeData {
    private val checked: MutableSet<Pair<LocalDate, MedicationCheckKey>> by lazy { sampleChecks(store).toMutableSet() }

    override suspend fun getDailyChecks(date: LocalDate): ApiResult<DailyMedicationChecks> = ApiResult.Success(dailyChecksOn(date))

    override suspend fun getProgress(
        from: LocalDate,
        to: LocalDate,
    ): ApiResult<List<DailyMedicationProgress>> =
        ApiResult.Success(
            generateSequence(from) { it.plus(1, DateTimeUnit.DAY) }
                .takeWhile { it <= to }
                .map { date -> progressOn(date, store.bundlesOn(date)) }
                .toList(),
        )

    override suspend fun setChecked(
        date: LocalDate,
        keys: List<MedicationCheckKey>,
        checked: Boolean,
    ): ApiResult<DailyMedicationChecks> {
        val entries = keys.map { date to it }.toSet()
        if (checked) this.checked.addAll(entries) else this.checked.removeAll(entries)
        return ApiResult.Success(dailyChecksOn(date))
    }

    // 가상 체크는 가상 묶음으로 만들어, 묶음을 되돌린 뒤에 불러야 함
    override fun reset() {
        checked.clear()
        checked += sampleChecks(store)
    }

    private fun dailyChecksOn(date: LocalDate): DailyMedicationChecks {
        val bundles = store.bundlesOn(date)
        return DailyMedicationChecks(
            date = date,
            timeSlots = timeSlotsOn(date, bundles),
            progress = progressOn(date, bundles),
            hasRegisteredMedication = bundles.isNotEmpty() || store.bundles.isNotEmpty(),
        )
    }

    private fun timeSlotsOn(
        date: LocalDate,
        bundles: List<MedicationBundle>,
    ): List<TimeSlotMedications> =
        MedicationTimeSlot.entries.mapNotNull { slot ->
            val scheduled = bundles.mapNotNull { bundle -> bundle.scheduledOn(date, slot) }
            if (scheduled.isEmpty()) null else TimeSlotMedications(timeSlot = slot, bundles = scheduled)
        }

    /**
     * 한 시간대에 보일 묶음, 그 시간대에 매일 먹는 약이 있으면 필요할 때 먹는 약도 같은 목록에 함께 둠
     * 그날 매일 먹는 약이 하나도 없으면 필요할 때 먹는 약만 [MedicationTimeSlot.AS_NEEDED] 자리에 둠
     */
    private fun MedicationBundle.scheduledOn(
        date: LocalDate,
        slot: MedicationTimeSlot,
    ): ScheduledBundle? {
        val daily = medications.filter { isDailyOn(it, date) }
        val shown =
            if (slot == MedicationTimeSlot.AS_NEEDED) {
                if (daily.isEmpty()) medications.filter { it.isAsNeeded } else emptyList()
            } else {
                val inSlot = daily.filter { slot in it.timeSlots }
                if (inSlot.isEmpty()) emptyList() else medications.filter { it in inSlot || it.isAsNeeded }
            }
        if (shown.isEmpty()) return null
        return ScheduledBundle(
            id = id,
            name = name,
            timings =
                shown
                    .filterNot { it.isAsNeeded }
                    .mapNotNull { it.timing }
                    .distinct()
                    .sorted(),
            medications = shown.map { it.scheduledOn(date, slot, bundleId = id) },
        )
    }

    private fun Medication.scheduledOn(
        date: LocalDate,
        slot: MedicationTimeSlot,
        bundleId: String,
    ): ScheduledMedication =
        ScheduledMedication(
            id = id,
            name = name,
            dose = dose,
            isAsNeeded = isAsNeeded,
            isChecked = (date to checkKeyOf(slot, bundleId)) in checked,
        )

    // 필요할 때 먹는 약의 체크는 시간대와 상관없이 하루에 하나
    private fun Medication.checkKeyOf(
        slot: MedicationTimeSlot,
        bundleId: String,
    ): MedicationCheckKey = MedicationCheckKey(if (isAsNeeded) MedicationTimeSlot.AS_NEEDED else slot, bundleId, id)

    // 서버가 계산하는 값, 약 하나와 시간대 하나를 한 칸으로 세고 필요할 때 먹는 약은 세지 않음
    private fun progressOn(
        date: LocalDate,
        bundles: List<MedicationBundle>,
    ): DailyMedicationProgress {
        val dailyKeys = bundles.dailyKeysOn(date)
        return DailyMedicationProgress(
            date = date,
            plannedCount = dailyKeys.size,
            checkedCount = dailyKeys.count { (date to it) in checked },
        )
    }
}

// 그날 먹을 약(필요할 때 먹는 약 제외)의 자리 목록
private fun List<MedicationBundle>.dailyKeysOn(date: LocalDate): List<MedicationCheckKey> =
    flatMap { bundle ->
        bundle.medications
            .filter { bundle.isDailyOn(it, date) }
            .flatMap { medication -> medication.timeSlots.map { MedicationCheckKey(it, bundle.id, medication.id) } }
    }

private fun sampleChecks(store: FakeMedicationStore): Set<Pair<LocalDate, MedicationCheckKey>> {
    val partlyTakenDay = store.seedDate.minus(PARTLY_TAKEN_DAYS_AGO, DateTimeUnit.DAY)
    return (1..SEEDED_PAST_DAYS)
        .map { store.seedDate.minus(it, DateTimeUnit.DAY) }
        .flatMap { date ->
            store
                .bundlesOn(date)
                .dailyKeysOn(date)
                // 지난 날부터 먹은 것으로 새로 등록한 약은 체크하지 않은 상태로 둠
                .filterNot { it.bundleId.startsWith(CREATED_BUNDLE_ID_PREFIX) }
                .filter { date != partlyTakenDay || it.timeSlot == MedicationTimeSlot.MORNING }
                .map { date to it }
        }.toSet()
}

private const val SEEDED_PAST_DAYS = 7
private const val PARTLY_TAKEN_DAYS_AGO = 2
