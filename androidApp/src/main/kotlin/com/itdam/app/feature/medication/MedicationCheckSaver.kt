package com.itdam.app.feature.medication

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.DailyMedicationChecks
import com.itdam.app.domain.model.MedicationCheckChange
import com.itdam.app.domain.repository.MedicationCheckRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/**
 * 02-01 홈과 04-01 복약 기록에서 누른 체크를 누른 순서대로 하나씩 저장
 * 화면을 떠나도 저장이 끊기지 않도록 앱이 켜져 있는 동안 하나만 두고 [scope]에서 저장
 */
internal class MedicationCheckSaver(
    private val medicationCheckRepository: MedicationCheckRepository,
    private val scope: CoroutineScope,
) {
    private val waiting = ArrayDeque<PendingCheck>()
    private var worker: Job? = null
    private var nextId = 0

    private val eventFlow = MutableSharedFlow<MedicationCheckSaveEvent>(extraBufferCapacity = Int.MAX_VALUE)
    private val failureChannel = Channel<Unit>(Channel.CONFLATED)

    /** 저장할 체크가 늘거나 끝날 때, 처음 들으면 아직 저장하지 않은 체크부터 받음 */
    val events: Flow<MedicationCheckSaveEvent> =
        eventFlow.onSubscription {
            if (waiting.isNotEmpty()) emit(MedicationCheckSaveEvent.Added(waiting.toList()))
        }

    /** 저장하지 못함, 그때 보고 있는 화면 하나만 받음 */
    val failures: Flow<Unit> = failureChannel.receiveAsFlow()

    /** 체크를 저장할 차례에 넣음 */
    fun save(change: MedicationCheckChange) {
        val pending = PendingCheck(id = nextId++, change = change)
        waiting += pending
        eventFlow.tryEmit(MedicationCheckSaveEvent.Added(listOf(pending)))
        if (worker?.isActive != true) worker = scope.launch { saveInOrder() }
    }

    private suspend fun saveInOrder() {
        while (waiting.isNotEmpty()) {
            val pending = waiting.first()
            val change = pending.change
            when (val result = medicationCheckRepository.setChecked(change.date, change.keys, change.checked)) {
                is ApiResult.Success -> {
                    finish(listOf(pending), saved = result.data)
                }

                // 서버가 이 체크만 거절했으므로 나머지는 이어서 저장
                is ApiResult.ServerError -> {
                    fail(listOf(pending))
                }

                // 연결이 끊겨 나머지도 저장할 수 없음
                is ApiResult.NetworkError, is ApiResult.UnknownError -> {
                    fail(waiting.toList())
                }
            }
        }
    }

    private fun fail(checks: List<PendingCheck>) {
        finish(checks, saved = null)
        failureChannel.trySend(Unit)
    }

    private fun finish(
        checks: List<PendingCheck>,
        saved: DailyMedicationChecks?,
    ) {
        waiting.removeAll(checks)
        eventFlow.tryEmit(MedicationCheckSaveEvent.Finished(ids = checks.map { it.id }.toSet(), saved = saved))
    }
}

/** 아직 저장이 끝나지 않은 체크, 같은 체크를 여러 번 눌러도 구분하도록 [id]를 붙임 */
internal data class PendingCheck(
    val id: Int,
    val change: MedicationCheckChange,
)

/** 체크 저장의 진행 */
internal sealed interface MedicationCheckSaveEvent {
    /** 저장할 체크가 늘어남, 화면은 저장을 기다리지 않고 바로 반영 */
    data class Added(
        val checks: List<PendingCheck>,
    ) : MedicationCheckSaveEvent

    /**
     * 저장이 끝남
     *
     * @param saved 저장한 뒤의 그날 체크, 저장하지 못했으면 null이고 화면은 서버의 기록을 다시 조회
     */
    data class Finished(
        val ids: Set<Int>,
        val saved: DailyMedicationChecks?,
    ) : MedicationCheckSaveEvent
}
