package com.itdam.app.feature.draft

import com.itdam.app.domain.model.InputDraft
import com.itdam.app.domain.model.InputDraftKey
import com.itdam.app.domain.repository.InputDraftRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * 03-05 · 03-09 · 04-05에서 적는 대로 기기에 남기고, 저장했거나 버리면 지움
 * 화면을 떠나도 끊기지 않도록 앱이 켜져 있는 동안 하나만 두고 [scope]에서 처리
 * 적는 속도보다 기기에 쓰는 것이 늦으면 중간 내용은 건너뛰고 마지막 내용만 남김
 */
internal class InputDraftSaver(
    private val inputDraftRepository: InputDraftRepository,
    private val scope: CoroutineScope,
) {
    // 값이 null이면 지울 차례
    private val waiting = linkedMapOf<InputDraftKey, InputDraft?>()
    private var worker: Job? = null

    // 앱을 새로 켠 뒤 홈에서 한 번만 묻고, 묻기 전에 이미 이어서 적기 시작했으면 묻지 않음
    private var canAsk = true

    /** [key]의 적던 내용, 아직 기기에 쓰지 않은 것이 있으면 그것을 돌려줌 */
    suspend fun getDraft(key: InputDraftKey): InputDraft? {
        val draft = if (key in waiting) waiting[key] else inputDraftRepository.getDraft(key)
        if (draft != null) canAsk = false
        return draft
    }

    /** 앱을 새로 켜고 홈에 처음 왔을 때 이어서 쓸지 물을 것, 그 뒤로는 null */
    suspend fun takeDraftToAsk(): InputDraftKey? {
        if (!canAsk) return null
        canAsk = false
        return inputDraftRepository.getDraftToAsk()?.key
    }

    /** 홈에서 [key]의 내용을 이어서 쓸지 답함, 더 적기 전에는 앱을 다시 켜도 묻지 않음 */
    fun markAsked(key: InputDraftKey) {
        scope.launch { inputDraftRepository.markAsked(key) }
    }

    fun save(draft: InputDraft) {
        canAsk = false
        enqueue(draft.key, draft)
    }

    fun delete(key: InputDraftKey) = enqueue(key, null)

    /** 진료를 지웠거나 이미 지워졌을 때, 그 진료의 메모와 요약을 함께 지움 */
    fun deleteVisit(visitId: String) {
        delete(InputDraftKey.Memo(visitId))
        delete(InputDraftKey.Summary(visitId))
    }

    private fun enqueue(
        key: InputDraftKey,
        draft: InputDraft?,
    ) {
        waiting[key] = draft
        if (worker?.isActive != true) worker = scope.launch { writeAll() }
    }

    private suspend fun writeAll() {
        while (waiting.isNotEmpty()) {
            val (key, draft) = waiting.entries.first().let { it.key to it.value }
            if (draft == null) inputDraftRepository.deleteDraft(key) else inputDraftRepository.saveDraft(draft)
            // 쓰는 동안 더 적었으면 남겨 두고 이어서 씀
            if (waiting[key] === draft) waiting.remove(key)
        }
    }
}
