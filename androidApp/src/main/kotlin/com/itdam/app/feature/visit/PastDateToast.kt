package com.itdam.app.feature.visit

import androidx.compose.material3.SnackbarHostState
import com.itdam.app.designsystem.component.showToast

/** 03-02 방문일이나 03-09 다음 예약 날짜가 자정을 넘겨 지난 날짜가 됐을 때의 토스트, 고른 날짜는 비워 둠 */
internal suspend fun SnackbarHostState.showPastDateToast() {
    showToast(message = PAST_DATE_TEXT)
}

// 임시 - 문구 확정되면 교체
private const val PAST_DATE_TEXT = "지난 날짜예요. 날짜를 다시 골라 주세요"
