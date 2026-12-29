package com.itdam.app.data.remote

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.isNotFound
import com.itdam.app.core.result.map
import com.itdam.app.core.result.safeApiCall
import com.itdam.app.core.time.TimeProvider
import com.itdam.app.domain.model.BloodPressure
import com.itdam.app.domain.model.BloodSugar
import com.itdam.app.domain.model.VisitCard
import com.itdam.app.domain.model.VisitMemo
import com.itdam.app.domain.model.VisitSchedule
import com.itdam.app.domain.model.VisitSummary
import com.itdam.app.domain.repository.VisitRepository
import com.itdam.app.domain.rule.VisitCardOrder
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.datetime.LocalDate

/** 서버에 진료 일정과 질문 · 메모 · 수치 · 요약 저장 · 조회 */
internal class RemoteVisitRepository(
    private val client: HttpClient,
    private val timeProvider: TimeProvider,
) : VisitRepository {
    // 마지막으로 연 진료, 저장할 때 고친 수치만 보내는 데 씀. 수치 저장에 실패하면 서버의 값을 알 수 없어 비움
    private var opened: AppointmentResponse? = null

    override suspend fun getUpcomingVisitCards(): ApiResult<List<VisitCard>> = getCards(UPCOMING_SCOPE)

    override suspend fun getAllVisitCards(): ApiResult<List<VisitCard>> =
        coroutineScope {
            val upcomingRequest = async { getCards(UPCOMING_SCOPE) }
            val pastRequest = async { getCards(PAST_SCOPE) }
            val upcoming = upcomingRequest.await()
            val past = pastRequest.await()
            if (upcoming !is ApiResult.Success) return@coroutineScope upcoming
            past.map { cards -> (upcoming.data + cards).distinctBy { it.id }.sortedWith(VisitCardOrder) }
        }

    override suspend fun getVisitDays(
        from: LocalDate,
        to: LocalDate,
    ): ApiResult<Set<LocalDate>> =
        safeApiCall<DoseProgressResponse> {
            client.get(PROGRESS_PATH) {
                parameter("from", from)
                parameter("to", to)
            }
        }.map { response ->
            response.days
                .filter { it.hasAppointment }
                .map { it.date }
                .toSet()
        }

    override suspend fun getVisitSchedule(visitId: String): ApiResult<VisitSchedule> = open(visitId).map { it.toSchedule() }

    override suspend fun createVisitSchedule(schedule: VisitSchedule): ApiResult<String> =
        safeApiCall<AppointmentResponse> {
            client.post(APPOINTMENTS_PATH) { setBodyWithNulls(schedule.toRequest()) }
        }.map { it.id.toString() }

    override suspend fun updateVisitSchedule(
        visitId: String,
        schedule: VisitSchedule,
    ): ApiResult<Unit> = safeApiCall<Unit> { client.put(pathOf(visitId)) { setBodyWithNulls(schedule.toRequest()) } }

    /** 진료 삭제, 이미 없는 진료면 지운 것으로 봄 */
    override suspend fun deleteVisitSchedule(visitId: String): ApiResult<Unit> {
        val result = safeApiCall<Unit> { client.delete(pathOf(visitId)) }
        return if (result.isNotFound) ApiResult.Success(Unit) else result
    }

    override suspend fun getVisitMemo(visitId: String): ApiResult<VisitMemo> = open(visitId).map { it.toMemo() }

    override suspend fun saveVisitMemo(
        visitId: String,
        memo: VisitMemo,
    ): ApiResult<Unit> {
        val vitals = saveVitals(visitId, memo.bloodPressure, memo.bloodSugar)
        if (vitals !is ApiResult.Success) return vitals
        return safeApiCall<Unit> { client.put("${pathOf(visitId)}/memo") { setBodyWithNulls(memo.toMemoDto()) } }
    }

    override suspend fun startVisit(visitId: String): ApiResult<Unit> = safeApiCall<Unit> { client.post("${pathOf(visitId)}/start") }

    override suspend fun getVisitSummary(visitId: String): ApiResult<VisitSummary> {
        val result = open(visitId)
        if (result !is ApiResult.Success) return result.map { VisitSummary() }
        val memo = result.data.toMemo()
        var saved = result.data.summary
        var nextPrepNote: String? = null
        // 요약에는 저장할 때의 준비사항만 있어, 일정 화면에서 고친 지금 값을 다음 진료에서 읽음
        // 다른 답으로 바꿔도 앞서 만든 다음 진료가 함께 오므로 [있어요]일 때만 읽음
        saved?.takeIf { it.nextVisitKnown == NextVisitKnownDto.KNOWN }?.nextAppointment?.let { nextVisit ->
            val next = fetch(nextVisit.id.toString())
            when {
                next is ApiResult.Success -> nextPrepNote = next.data.prepNote

                // 요약을 읽는 사이에 다음 진료를 지웠어도 이 진료의 요약은 엶
                next.isNotFound -> saved = saved.copy(nextAppointment = null)

                else -> return next.map { VisitSummary() }
            }
        }
        val summary = saved?.toSummary(nextPrepNote) ?: VisitSummary()
        return ApiResult.Success(summary.copy(bloodPressure = memo.bloodPressure, bloodSugar = memo.bloodSugar))
    }

    override suspend fun saveVisitSummary(
        visitId: String,
        summary: VisitSummary,
    ): ApiResult<Unit> {
        val vitals = saveVitals(visitId, summary.bloodPressure, summary.bloodSugar)
        if (vitals !is ApiResult.Success) return vitals
        return safeApiCall<Unit> { client.put("${pathOf(visitId)}/summary") { setBodyWithNulls(summary.toRequest()) } }
    }

    /** 저장된 값과 다른 수치만 저장, 고치지 않은 혈압까지 보내면 잰 시각이 저장할 때마다 바뀜 */
    private suspend fun saveVitals(
        visitId: String,
        bloodPressure: BloodPressure?,
        bloodSugar: BloodSugar?,
    ): ApiResult<Unit> {
        val visit =
            opened?.takeIf { it.id.toString() == visitId } ?: when (val result = open(visitId)) {
                is ApiResult.Success -> result.data
                else -> return result.map { }
            }
        val saved = visit.toMemo()
        // 앞의 저장에서 혈압만 저장된 줄 모르고 비운 경우, 서버에서 지울 수 없어 저장된 것처럼 넘기지 않음
        if (bloodPressure == null && saved.bloodPressure != null) {
            return ApiResult.UnknownError(IllegalStateException(CLEARED_BLOOD_PRESSURE_MESSAGE))
        }
        if (bloodPressure != null && bloodPressure != saved.bloodPressure) {
            val request = BloodPressureRequest(bloodPressure.systolic, bloodPressure.diastolic, measuredAt = timeProvider.now())
            val result = safeApiCall<Unit> { client.put("${pathOf(visitId)}/vitals/bp") { setBodyWithNulls(request) } }
            if (result !is ApiResult.Success) {
                opened = null
                return result
            }
            rememberVitals(visitId) { it.copy(bloodPressure = BloodPressureResponse(bloodPressure.systolic, bloodPressure.diastolic)) }
        }
        if (bloodSugar == saved.bloodSugar) return ApiResult.Success(Unit)
        val request = bloodSugar.toDto()
        return safeApiCall<Unit> { client.put("${pathOf(visitId)}/vitals/glucose") { setBodyWithNulls(request) } }
            .also { result -> if (result is ApiResult.Success) rememberVitals(visitId) { it.copy(glucose = request) } else opened = null }
    }

    // 수치는 저장되고 질문이나 요약만 실패했을 때, 수치를 되돌려 다시 저장하면 다시 보내도록 저장한 값을 기억
    private fun rememberVitals(
        visitId: String,
        change: (VitalsDto) -> VitalsDto,
    ) {
        opened = opened?.let { if (it.id.toString() == visitId) it.copy(vitals = change(it.vitals)) else it }
    }

    private suspend fun getCards(scope: String): ApiResult<List<VisitCard>> =
        safeApiCall<List<AppointmentCardResponse>> {
            client.get(APPOINTMENTS_PATH) { parameter("scope", scope) }
        }.map { cards -> cards.map { it.toCard() } }

    private suspend fun open(visitId: String): ApiResult<AppointmentResponse> =
        fetch(visitId).also { result -> if (result is ApiResult.Success) opened = result.data }

    private suspend fun fetch(visitId: String): ApiResult<AppointmentResponse> =
        safeApiCall<AppointmentResponse> { client.get(pathOf(visitId)) }

    private fun pathOf(visitId: String): String = "$APPOINTMENTS_PATH/$visitId"

    private companion object {
        const val APPOINTMENTS_PATH = "appointments"
        const val PROGRESS_PATH = "doses/progress"
        const val UPCOMING_SCOPE = "upcoming"
        const val PAST_SCOPE = "past"
        const val CLEARED_BLOOD_PRESSURE_MESSAGE = "저장된 혈압은 지울 수 없음"
    }
}
