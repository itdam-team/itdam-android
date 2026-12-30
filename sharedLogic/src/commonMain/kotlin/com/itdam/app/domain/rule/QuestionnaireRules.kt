package com.itdam.app.domain.rule

import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.PresenceAnswer
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.domain.model.QuestionnaireItemStatus

/**
 * [item]보다 뒤 번호의 미응답 항목 가운데 가장 앞의 항목, 없으면 null
 * [건너뛰기]를 누른 뒤 갈 곳에 사용 (01-05 [4])
 */
public fun findLaterUnansweredItem(
    statuses: Map<QuestionnaireItem, QuestionnaireItemStatus>,
    item: QuestionnaireItem,
): QuestionnaireItem? = QuestionnaireItem.entries.drop(item.ordinal + 1).firstOrNull { statuses.isUnanswered(it) }

/**
 * [item]을 마친 뒤 이어서 작성할 항목, 뒤 번호의 미응답 항목을 먼저 찾고 없으면 앞 번호에서 찾음
 * 미응답 항목이 없으면 null (01-13 [1])
 */
public fun findNextUnansweredItem(
    statuses: Map<QuestionnaireItem, QuestionnaireItemStatus>,
    item: QuestionnaireItem,
): QuestionnaireItem? =
    findLaterUnansweredItem(statuses, item)
        ?: QuestionnaireItem.entries.take(item.ordinal).firstOrNull { statuses.isUnanswered(it) }

/** 번호가 가장 앞인 미응답 항목, 없으면 null, 05-01 "건강 카드를 완성해 주세요"에서 갈 곳에 사용 */
public fun findFirstUnansweredItem(statuses: Map<QuestionnaireItem, QuestionnaireItemStatus>): QuestionnaireItem? =
    QuestionnaireItem.entries.firstOrNull { statuses.isUnanswered(it) }

/** 작성 완료이거나 건너뛴 항목 수, 01-13과 05-01 "4개 항목 중 n개 입력 완료"의 n */
public fun countAnsweredItems(statuses: Map<QuestionnaireItem, QuestionnaireItemStatus>): Int =
    QuestionnaireItem.entries.count { !statuses.isUnanswered(it) }

/** 미응답 항목이 하나라도 있는지, 01-04 아래 버튼 이름을 고를 때 사용 */
public fun hasUnansweredItem(statuses: Map<QuestionnaireItem, QuestionnaireItemStatus>): Boolean =
    QuestionnaireItem.entries.any { statuses.isUnanswered(it) }

/**
 * 등록한 약과 맞춘 지금 먹는 약 답, [있어요]인데 등록한 약이 없으면 미응답으로 봄
 * 서버는 약을 모두 지워도 [있어요] 답을 그대로 두어, 약 없이 작성 완료로 보이지 않도록 앱에서 판단
 */
public fun currentMedicationAnswer(
    savedAnswer: PresenceAnswer,
    bundles: List<MedicationBundle>,
): PresenceAnswer = if (savedAnswer == PresenceAnswer.YES && bundles.isEmpty()) PresenceAnswer.UNANSWERED else savedAnswer

/** 띄어쓰기만 다른 병명인지, 서버가 같은 병으로 보아 두 개를 함께 저장할 수 없음 */
public fun isSameDiseaseName(
    first: String,
    second: String,
): Boolean = first.filterNot { it.isWhitespace() } == second.filterNot { it.isWhitespace() }

/** 상태를 받지 못한 항목은 미응답으로 봄 */
private fun Map<QuestionnaireItem, QuestionnaireItemStatus>.isUnanswered(item: QuestionnaireItem): Boolean =
    (this[item] ?: QuestionnaireItemStatus.UNANSWERED) == QuestionnaireItemStatus.UNANSWERED
