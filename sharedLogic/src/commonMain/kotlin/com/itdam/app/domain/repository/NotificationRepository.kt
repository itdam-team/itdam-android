package com.itdam.app.domain.repository

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.NotificationKind
import com.itdam.app.domain.model.NotificationSettings
import com.itdam.app.domain.model.ReceivedNotificationPage

/** 06-03 알림 설정과 06-04 받은 알림 */
public interface NotificationRepository {
    /** 알림 설정 조회 */
    public suspend fun getNotificationSettings(): ApiResult<NotificationSettings>

    /** 토글을 바꿀 때 두 알림의 켜짐 여부를 함께 저장 */
    public suspend fun saveNotificationSettings(
        isMedicationEnabled: Boolean,
        isVisitEnabled: Boolean,
    ): ApiResult<Unit>

    /**
     * 받은 알림을 최근 순으로 한 묶음 조회, [kind]가 null이면 모든 종류
     * [cursor]는 앞 묶음의 [ReceivedNotificationPage.nextCursor], 처음이면 null
     */
    public suspend fun getReceivedNotifications(
        kind: NotificationKind?,
        cursor: String?,
    ): ApiResult<ReceivedNotificationPage>
}
