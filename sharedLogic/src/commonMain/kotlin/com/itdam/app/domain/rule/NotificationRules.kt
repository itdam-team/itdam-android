package com.itdam.app.domain.rule

import com.itdam.app.domain.model.NotificationKind
import kotlinx.datetime.LocalDate

/** 06-04 알림이나 푸시를 눌렀을 때 홈에서 고를 날짜, 복약 알림은 그 알림의 [targetDate]이고 진료 알림은 [today] */
public fun notificationHomeDate(
    kind: NotificationKind,
    targetDate: LocalDate?,
    today: LocalDate,
): LocalDate =
    when (kind) {
        NotificationKind.MEDICATION -> targetDate ?: today
        NotificationKind.VISIT -> today
    }
