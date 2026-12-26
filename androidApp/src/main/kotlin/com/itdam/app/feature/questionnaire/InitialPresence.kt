package com.itdam.app.feature.questionnaire

import com.itdam.app.domain.model.PresenceAnswer

/**
 * 문진 항목을 열 때 "있나요?" 질문에 먼저 골라 둘 답
 * [없어요]로 저장한 항목만 [없어요]로 열고, 미응답과 건너뜀은 [있어요]를 골라 두어 아래 칸이 바로 보이게 함
 */
internal fun PresenceAnswer.toInitialPresence(): PresenceAnswer = if (this == PresenceAnswer.NO) PresenceAnswer.NO else PresenceAnswer.YES
