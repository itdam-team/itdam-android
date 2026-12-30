package com.itdam.app.domain.repository

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.DailyMedicationChecks
import com.itdam.app.domain.model.DailyMedicationProgress
import com.itdam.app.domain.model.MedicationCheckKey
import kotlinx.datetime.LocalDate

/** 날짜별 복약 체크 조회와 저장 */
public interface MedicationCheckRepository {
    /** [date]에 먹던 묶음과 복약 체크 조회, 먹기 시작한 날 이전의 묶음은 없음 */
    public suspend fun getDailyChecks(date: LocalDate): ApiResult<DailyMedicationChecks>

    /** [from]부터 [to]까지(둘 다 포함) 날짜별 복용 진행도 조회 */
    public suspend fun getProgress(
        from: LocalDate,
        to: LocalDate,
    ): ApiResult<List<DailyMedicationProgress>>

    /**
     * [date]의 [keys] 약들을 [checked]로 저장하고 저장한 뒤의 그날 체크를 돌려줌, 거짓이면 체크 취소
     * 한 묶음의 매일 먹는 약은 하나만 담거나 그 시간대의 것을 모두 담음
     */
    public suspend fun setChecked(
        date: LocalDate,
        keys: List<MedicationCheckKey>,
        checked: Boolean,
    ): ApiResult<DailyMedicationChecks>
}
