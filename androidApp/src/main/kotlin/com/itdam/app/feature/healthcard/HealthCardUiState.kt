package com.itdam.app.feature.healthcard

import com.itdam.app.domain.model.HealthCard
import com.itdam.app.domain.model.HealthCardSharingItem
import com.itdam.app.domain.model.QuestionnaireItem
import com.itdam.app.feature.questionnaire.LoadState

/**
 * 05-01 건강 카드 시트 상태
 *
 * @param card 마지막으로 불러온 카드 내용, 다시 불러오는 동안에도 그대로 보여 줌
 * @param expandedItems "...더 보기"로 펼친 구역
 * @param answeredCount 작성 완료이거나 건너뛴 문진 항목 수
 * @param firstUnansweredItem 답하지 않은 첫 문진 항목, 없으면 null이고 완성 안내를 숨김
 */
internal data class HealthCardUiState(
    val loadState: LoadState = LoadState.Loading,
    val card: HealthCard? = null,
    val expandedItems: Set<HealthCardSharingItem> = emptySet(),
    val answeredCount: Int = 0,
    val firstUnansweredItem: QuestionnaireItem? = null,
) {
    /** QR로 보는 사람에게 내용 없이 비공개로만 보이는 구역인지, 본인에게는 내용을 그대로 보여 줌 */
    fun isPrivate(item: HealthCardSharingItem): Boolean = item !in card?.visibleItems.orEmpty()
}
