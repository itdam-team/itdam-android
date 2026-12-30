package com.itdam.app.data.remote

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.map
import com.itdam.app.core.result.safeApiCall
import com.itdam.app.domain.model.DailyMedicationChecks
import com.itdam.app.domain.model.DailyMedicationProgress
import com.itdam.app.domain.model.MedicationCheckKey
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.repository.MedicationCheckRepository
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import kotlinx.datetime.LocalDate

/** 서버에 날짜별 복약 체크 저장 · 조회 */
internal class RemoteMedicationCheckRepository(
    private val client: HttpClient,
) : MedicationCheckRepository {
    override suspend fun getDailyChecks(date: LocalDate): ApiResult<DailyMedicationChecks> =
        safeApiCall<DayDosesResponse> {
            client.get(DOSES_PATH) { parameter("date", date) }
        }.map { it.toDailyChecks() }

    override suspend fun getProgress(
        from: LocalDate,
        to: LocalDate,
    ): ApiResult<List<DailyMedicationProgress>> =
        safeApiCall<DoseProgressResponse> {
            client.get(PROGRESS_PATH) {
                parameter("from", from)
                parameter("to", to)
            }
        }.map { response -> response.days.map { it.toProgress() } }

    /** 묶음마다 요청 하나씩 차례로 저장, 하나라도 실패하면 멈추고 그 실패를 돌려줌 */
    override suspend fun setChecked(
        date: LocalDate,
        keys: List<MedicationCheckKey>,
        checked: Boolean,
    ): ApiResult<DailyMedicationChecks> {
        var result: ApiResult<DailyMedicationChecks>? = null
        for (request in keys.toRequests(date, checked)) {
            val saved = safeApiCall<DayDosesResponse> { client.put(CHECKS_PATH) { setBody(request) } }.map { it.toDailyChecks() }
            if (saved !is ApiResult.Success) return saved
            result = saved
        }
        return result ?: getDailyChecks(date)
    }

    private companion object {
        const val DOSES_PATH = "doses"
        const val PROGRESS_PATH = "doses/progress"
        const val CHECKS_PATH = "doses/checks"
    }
}

private fun List<MedicationCheckKey>.toRequests(
    date: LocalDate,
    checked: Boolean,
): List<DoseCheckRequest> = groupBy { it.bundleId }.flatMap { (bundleId, keys) -> bundleRequests(date, bundleId, keys, checked) }

/** 묶음 하나의 요청, 매일 먹는 약은 시간대마다 하나로 묶고 필요할 때 먹는 약은 첫 요청에 함께 담음 */
private fun bundleRequests(
    date: LocalDate,
    bundleId: String,
    keys: List<MedicationCheckKey>,
    checked: Boolean,
): List<DoseCheckRequest> {
    val (asNeeded, daily) = keys.partition { it.timeSlot == MedicationTimeSlot.AS_NEEDED }
    val asNeededIds = asNeeded.map { it.medicationId.toLong() }
    if (daily.isEmpty()) {
        // 필요할 때 먹는 약만 체크할 때는 시간대가 없어 첫 약을 범위로 보냄
        return listOf(
            DoseCheckRequest(
                date = date,
                scope = DoseCheckScopeDto.MEDICATION,
                medicationId = asNeededIds.first(),
                checked = checked,
                asNeededMedicationIds = asNeededIds.drop(1),
            ),
        )
    }
    return daily.groupBy { it.timeSlot }.entries.mapIndexed { index, (timeSlot, slotKeys) ->
        val medicationId = slotKeys.singleOrNull()?.medicationId?.toLong()
        DoseCheckRequest(
            date = date,
            scope = if (medicationId != null) DoseCheckScopeDto.MEDICATION else DoseCheckScopeDto.BUNDLE,
            slot = timeSlot.toDto(),
            bundleId = if (medicationId == null) bundleId.toLong() else null,
            medicationId = medicationId,
            checked = checked,
            asNeededMedicationIds = if (index == 0) asNeededIds else emptyList(),
        )
    }
}
