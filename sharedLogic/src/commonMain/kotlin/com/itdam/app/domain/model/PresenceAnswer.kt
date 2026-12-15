package com.itdam.app.domain.model

/**
 * 문진 질문의 "있나요?" 답, 건너뜀과 미응답을 없어요로 바꾸지 않고 구분
 * 잘 몰라요는 01-12 지금 먹는 약에만 있음
 */
public enum class PresenceAnswer {
    YES,
    NO,
    NOT_SURE,
    SKIPPED,
    UNANSWERED,
}
