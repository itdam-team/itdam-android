package com.itdam.app.feature.questionnaire

import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.model.QuestionnaireItemStatus

/** 01-04 체크리스트의 항목 이름, 01-13 [이어서 작성] 버튼에도 씀, 지금 먹는 약은 High fi 이름 */
internal val QuestionnaireItem.checklistName: String
    get() =
        when (this) {
            QuestionnaireItem.DIAGNOSED_DISEASE -> "진단받은 병"
            QuestionnaireItem.DRUG_REACTION -> "약 반응"
            QuestionnaireItem.SURGERY_HOSPITALIZATION -> "수술·입원 경험"
            QuestionnaireItem.CURRENT_MEDICATION -> "지금 먹고 있는 약"
        }

/** 01-04 항목 줄의 번호 붙은 이름, 예: "1. 진단받은 병" */
internal val QuestionnaireItem.numberedName: String
    get() = "$number. $checklistName"

/**
 * 문진 항목 화면 머리글의 제목, 예: "진단받은 병"
 * 지금 먹는 약은 체크리스트와 이름이 다름 (화면정의서 01-12 · High fi)
 * 순서 없이 고를 수 있어 진행도로 보이는 "1/4"는 빼고 High fi대로 이름만 씀
 */
internal val QuestionnaireItem.stepTitle: String
    get() = if (this == QuestionnaireItem.CURRENT_MEDICATION) CURRENT_MEDICATION_TITLE else checklistName

/** "있나요?" 질문의 선택 버튼 글, 건너뜀과 미응답은 버튼이 없어 빈 글 */
internal val PresenceAnswer.label: String
    get() =
        when (this) {
            PresenceAnswer.YES -> "있어요"
            PresenceAnswer.NO -> "없어요"
            PresenceAnswer.NOT_SURE -> "잘 몰라요"
            PresenceAnswer.SKIPPED, PresenceAnswer.UNANSWERED -> ""
        }

/** 01-04 항목 줄 아래의 상태 글 */
internal val QuestionnaireItemStatus.label: String
    get() =
        when (this) {
            QuestionnaireItemStatus.COMPLETED -> "작성 완료"
            QuestionnaireItemStatus.SKIPPED -> "건너뜀"
            QuestionnaireItemStatus.UNANSWERED -> "미응답"
        }

/** 화면에 보여 주는 항목 번호, 첫 항목이 1 */
private val QuestionnaireItem.number: Int
    get() = ordinal + FIRST_ITEM_NUMBER

private const val FIRST_ITEM_NUMBER = 1
private const val CURRENT_MEDICATION_TITLE = "지금 먹는 약"
