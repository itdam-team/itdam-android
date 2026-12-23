package com.itdam.app.domain.model

/** 문진 질문의 "있나요?" 답, 건너뜀과 미응답을 없어요로 바꾸지 않고 구분 */
public enum class PresenceAnswer {
    YES,
    NO,
    SKIPPED,
    UNANSWERED,
}
