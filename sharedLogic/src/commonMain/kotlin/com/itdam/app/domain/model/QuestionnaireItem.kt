package com.itdam.app.domain.model

/** 01-04 문진 체크리스트의 네 항목, 번호 순서대로 둠 */
public enum class QuestionnaireItem {
    /** 1. 진단받은 병 (01-05 · 01-06) */
    DIAGNOSED_DISEASE,

    /** 2. 약 반응 (01-07) */
    DRUG_REACTION,

    /** 3. 수술 · 입원 경험 (01-08 · 01-09 · 01-10) */
    SURGERY_HOSPITALIZATION,

    /** 4. 지금 먹는 약 (01-12) */
    CURRENT_MEDICATION,
}

/** 문진 항목 하나의 상태, 건너뜀도 답한 것으로 침 */
public enum class QuestionnaireItemStatus {
    COMPLETED,
    SKIPPED,
    UNANSWERED,
}
