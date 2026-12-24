package com.itdam.app.domain.repository

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.NotificationSettings
import com.itdam.app.domain.model.ReceivedNotification

/** 06-03 알림 설정과 06-04 받은 알림 */
public interface NotificationRepository {
    /** 알림 설정 조회 */
    public suspend fun getNotificationSettings(): ApiResult<NotificationSettings>

    /** 토글을 바꿀 때 두 알림의 켜짐 여부를 함께 저장 */
    public suspend fun saveNotificationSettings(
        isMedicationEnabled: Boolean,
        isVisitEnabled: Boolean,
    ): ApiResult<Unit>

    /** 받은 알림 전체, 최근 순 */
    public suspend fun getReceivedNotifications(): ApiResult<List<ReceivedNotification>>
}
