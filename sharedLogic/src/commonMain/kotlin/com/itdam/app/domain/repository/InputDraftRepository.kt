package com.itdam.app.domain.repository

import com.itdam.app.domain.model.InputDraft
import com.itdam.app.domain.model.InputDraftKey

/**
 * 03-05 · 03-09 · 04-05에서 적던 내용을 기기에 암호화해 보관, 서버로 보내지 않음
 * 로그인한 계정의 것만 돌려주고, 다른 계정으로 로그인하면 앞 계정의 것을 모두 지움
 * 로그인 전이면 보관하지 않고 없는 것으로 봄
 */
public interface InputDraftRepository {
    /** [key]의 적던 내용, 없으면 null */
    public suspend fun getDraft(key: InputDraftKey): InputDraft?

    /** 같은 [InputDraft.key]의 앞 내용을 바꿔 보관, 내용이 달라졌으면 홈에서 다시 물을 수 있게 됨 */
    public suspend fun saveDraft(draft: InputDraft)

    /** 저장했거나 버리기로 한 내용을 지움 */
    public suspend fun deleteDraft(key: InputDraftKey)

    /** 홈에서 이어서 쓸지 물을 것, 가장 최근에 쓰던 것 하나이고 이미 물었으면 null */
    public suspend fun getDraftToAsk(): InputDraft?

    /** [key]의 내용으로 이어서 쓸지 물었음, 더 적기 전에는 다시 묻지 않음 */
    public suspend fun markAsked(key: InputDraftKey)

    /** 로그아웃 · 탈퇴 때 모두 지움 */
    public suspend fun deleteAll()
}
