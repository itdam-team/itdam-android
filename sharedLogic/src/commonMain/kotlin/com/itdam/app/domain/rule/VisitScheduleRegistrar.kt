package com.itdam.app.domain.rule

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.isNotFound
import com.itdam.app.core.result.map
import com.itdam.app.core.result.mayHaveBeenSaved
import com.itdam.app.domain.model.VisitSchedule
import com.itdam.app.domain.repository.VisitRepository

/**
 * 03-02에서 새 진료 일정 등록, 저장에 실패한 뒤 다시 저장해도 같은 일정이 두 개 생기지 않게 함
 * 화면을 열 때마다 하나씩 만들어 그 화면에서 실패한 등록만 기억, 다른 화면의 등록까지 이어지면 다른 일정을 덮을 수 있음
 */
public class VisitScheduleRegistrar(
    private val repository: VisitRepository,
) {
    // 서버에 저장됐는지 알 수 없는 채로 실패한 등록
    private var unconfirmed: VisitSchedule? = null

    // 실패한 줄 알았으나 서버에 저장돼 있던 일정의 id
    private var alreadySavedId: String? = null

    /**
     * 새 일정을 등록하고 id를 돌려줌, 앞에서 실패한 등록이 서버에 있으면 새로 만들지 않고 그 일정을 [schedule]로 고침
     * 앞의 등록이 있는지 확인하지 못하면 보내지 않고 실패로 둠
     */
    public suspend fun register(schedule: VisitSchedule): ApiResult<String> {
        unconfirmed?.let { attempt ->
            val found = findSaved(attempt)
            if (found !is ApiResult.Success) return found.map { "" }
            unconfirmed = null
            val savedId = found.data
            if (savedId != null && attempt.normalized() == schedule.normalized()) return ApiResult.Success(savedId)
            alreadySavedId = savedId
        }
        alreadySavedId?.let { savedId ->
            val updated = repository.updateVisitSchedule(savedId, schedule)
            if (!updated.isNotFound) return updated.map { savedId }
            // 그사이 다른 기기에서 지웠으면 새로 등록
            alreadySavedId = null
        }
        return repository.createVisitSchedule(schedule).also { result ->
            if (result.mayHaveBeenSaved) unconfirmed = schedule
        }
    }

    /** [attempt]와 내용이 모두 같은 일정의 id, 없으면 null, 목록에는 병과 준비할 것이 없어 하나씩 열어 견줌 */
    private suspend fun findSaved(attempt: VisitSchedule): ApiResult<String?> {
        val sent = attempt.normalized()
        val cards = repository.getUpcomingVisitCards()
        if (cards !is ApiResult.Success) return cards.map { null }
        cards.data
            .filter { it.hospitalName == sent.hospitalText && it.date == sent.date && it.time == sent.time }
            .asReversed()
            .forEach { card ->
                val saved = repository.getVisitSchedule(card.id)
                when {
                    saved is ApiResult.Success -> if (saved.data.normalized() == sent) return ApiResult.Success(card.id)
                    !saved.isNotFound -> return saved.map { null }
                }
            }
        return ApiResult.Success(null)
    }
}
