package com.itdam.app.data.local

import com.itdam.app.core.auth.AccountIdProvider
import com.itdam.app.core.auth.SecureStorage
import com.itdam.app.domain.model.InputDraft
import com.itdam.app.domain.model.InputDraftKey
import com.itdam.app.domain.repository.InputDraftRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * [SecureStorage]에 적던 내용을 값 하나로 묶어 보관, 로그인 토큰과 같은 방식으로 암호화
 * 쓰는 동안 매번 복호화하지 않도록 읽은 값을 메모리에 둠
 */
internal class SecureInputDraftRepository(
    private val storage: SecureStorage,
    private val accountIdProvider: AccountIdProvider,
    private val json: Json,
) : InputDraftRepository {
    private val mutex = Mutex()
    private var cached = StoredDrafts()
    private var isLoaded = false

    override suspend fun getDraft(key: InputDraftKey): InputDraft? = mutex.withLock { entries().firstOrNull { it.draft.key == key }?.draft }

    override suspend fun saveDraft(draft: InputDraft) {
        mutex.withLock {
            val entries = entries()
            if (entries.any { it.draft == draft }) return
            // 가장 최근에 쓰던 것이 맨 뒤에 오게 둠
            change(entries.filterNot { it.draft.key == draft.key } + StoredDraft(draft))
        }
    }

    override suspend fun deleteDraft(key: InputDraftKey) {
        mutex.withLock {
            val entries = entries()
            if (entries.any { it.draft.key == key }) change(entries.filterNot { it.draft.key == key })
        }
    }

    override suspend fun getDraftToAsk(): InputDraft? = mutex.withLock { entries().lastOrNull()?.takeIf { !it.isAsked }?.draft }

    override suspend fun markAsked(key: InputDraftKey) {
        mutex.withLock { change(entries().map { if (it.draft.key == key) it.copy(isAsked = true) else it }) }
    }

    override suspend fun deleteAll() {
        mutex.withLock { store(StoredDrafts()) }
    }

    /** 지금 계정의 적던 내용, 다른 계정의 것이 남아 있으면 지움 */
    private suspend fun entries(): List<StoredDraft> {
        val accountId = accountIdProvider.accountId() ?: return emptyList()
        if (!isLoaded) {
            cached = storage.read(DRAFTS_KEY)?.let(::decode) ?: StoredDrafts()
            isLoaded = true
        }
        if (cached.entries.isNotEmpty() && cached.accountId != accountId) store(StoredDrafts())
        return cached.entries
    }

    private suspend fun change(entries: List<StoredDraft>) {
        val accountId = accountIdProvider.accountId() ?: return
        store(StoredDrafts(accountId = accountId, entries = entries))
    }

    // 기기에 쓰지 못해도 앱을 켜 둔 동안은 이어 쓰도록 메모리부터 바꿈
    private suspend fun store(drafts: StoredDrafts) {
        cached = drafts
        isLoaded = true
        if (drafts.entries.isEmpty()) storage.remove(DRAFTS_KEY) else storage.write(DRAFTS_KEY, json.encodeToString(drafts))
    }

    // 앱을 올리며 형식이 바뀌어 읽을 수 없으면 없는 것으로 봄
    private fun decode(value: String): StoredDrafts? =
        try {
            json.decodeFromString<StoredDrafts>(value)
        } catch (e: SerializationException) {
            null
        } catch (e: IllegalArgumentException) {
            null
        }

    internal companion object {
        const val DRAFTS_KEY = "input_drafts"
    }
}

/** 기기에 보관하는 모양, [entries]는 오래된 것부터 */
@Serializable
private data class StoredDrafts(
    val accountId: String? = null,
    val entries: List<StoredDraft> = emptyList(),
)

/** [isAsked]는 이 내용으로 홈에서 이어서 쓸지 이미 물었는지 */
@Serializable
private data class StoredDraft(
    val draft: InputDraft,
    val isAsked: Boolean = false,
)
