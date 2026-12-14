package com.itdam.app.feature.questionnaire

import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.model.QuestionnaireItemStatus

/** 01-04 체크리스트의 항목 이름, 01-13 [이어서 작성] 버튼에도 씀 (2026-12-14 사용자 결정) */
internal val QuestionnaireItem.checklistName: String
    get() =
        when (this) {
            QuestionnaireItem.DIAGNOSED_DISEASE -> "진단받은 병"
            QuestionnaireItem.DRUG_REACTION -> "약 반응"
            QuestionnaireItem.SURGERY_HOSPITALIZATION -> "수술·입원 경험"
            QuestionnaireItem.CURRENT_MEDICATION -> "지금 먹는 약"
        }

/** 01-04 항목 줄의 번호 붙은 이름, 예: "1. 진단받은 병" */
internal val QuestionnaireItem.numberedName: String
    get() = "${ordinal + 1}. $checklistName"

/** 01-04 항목 줄 아래의 상태 글 */
internal val QuestionnaireItemStatus.label: String
    get() =
        when (this) {
            QuestionnaireItemStatus.COMPLETED -> "작성 완료"
            QuestionnaireItemStatus.SKIPPED -> "건너뜀"
            QuestionnaireItemStatus.UNANSWERED -> "미응답"
        }
