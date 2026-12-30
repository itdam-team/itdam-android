package com.itdam.app.domain.model

/** 01-02 · 05-03 동의 저장을 서버가 처리한 결과 */
public enum class ConsentSaveResult {
    /** 동의를 저장함 */
    SAVED,

    /** 동의하는 사이 문서가 바뀌어 저장하지 않음, 새 문서를 불러와 다시 동의받아야 함 */
    DOCUMENTS_CHANGED,
}
