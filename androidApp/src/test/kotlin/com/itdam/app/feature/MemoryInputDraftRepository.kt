package com.itdam.app.feature

import com.itdam.app.domain.model.InputDraft
import com.itdam.app.domain.model.InputDraftKey
import com.itdam.app.domain.repository.InputDraftRepository

/** 기기의 암호화 저장소 대신 메모리에 두는 테스트용 저장소 */
internal class MemoryInputDraftRepository : InputDraftRepository {
    val drafts = linkedMapOf<InputDraftKey, InputDraft>()
    private val askedDrafts = mutableSetOf<InputDraft>()

    override suspend fun getDraft(key: InputDraftKey): InputDraft? = drafts[key]

    override suspend fun saveDraft(draft: InputDraft) {
        if (drafts[draft.key] == draft) return
        drafts.remove(draft.key)
        drafts[draft.key] = draft
    }

    override suspend fun deleteDraft(key: InputDraftKey) {
        drafts.remove(key)
    }

    override suspend fun getDraftToAsk(): InputDraft? = drafts.values.lastOrNull()?.takeIf { it !in askedDrafts }

    override suspend fun markAsked(key: InputDraftKey) {
        drafts[key]?.let(askedDrafts::add)
    }

    override suspend fun deleteAll() = drafts.clear()
}
