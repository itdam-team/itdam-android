package com.itdam.app.data.fake

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.EnvelopeReading
import com.itdam.app.domain.model.MedicationField
import com.itdam.app.domain.model.MedicationStorage
import com.itdam.app.domain.model.MedicationTimeSlot
import com.itdam.app.domain.model.MedicationTiming
import com.itdam.app.domain.model.ReadMedication
import com.itdam.app.domain.repository.EnvelopeReadRepository
import kotlinx.coroutines.delay
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * 가짜 약봉투 읽기, 사진을 보내거나 읽지 않고 잠시 뒤 언제나 같은 가상 약 세 개를 돌려줌
 * 둘째 약은 시간대와 투약일수를 읽지 못한 것으로 두어 확인이 필요한 상태를 보여 줌
 * 임시 - 글자 읽기 API 배포되면 실제 저장소로 교체
 *
 * @param readTime 읽는 데 걸리는 시간
 * @param isFailing 참이면 글자를 읽지 못한 결과를 돌려줌, debug 앱에서 실패 화면을 확인할 때 켬
 */
public class FakeEnvelopeReadRepository(
    private val readTime: Duration = SampleReadTime,
    public var isFailing: Boolean = false,
) : EnvelopeReadRepository {
    override suspend fun readEnvelope(
        image: ByteArray,
        capturedOn: LocalDate,
    ): ApiResult<EnvelopeReading> {
        delay(readTime)
        if (isFailing) return ApiResult.UnknownError(IllegalStateException(UNREADABLE_MESSAGE))
        return ApiResult.Success(sampleReading(capturedOn))
    }
}

// 조제일자를 찍은 날과 구분되도록 하루 전으로 둠
private fun sampleReading(capturedOn: LocalDate): EnvelopeReading =
    EnvelopeReading(
        dispensingDate = capturedOn.minus(1, DateTimeUnit.DAY),
        medications =
            listOf(
                ReadMedication(
                    name = "가상약P정",
                    dose = "1정",
                    timeSlots = setOf(MedicationTimeSlot.MORNING, MedicationTimeSlot.DINNER),
                    timing = MedicationTiming.AFTER_MEAL,
                    days = 7,
                    storage = MedicationStorage.ROOM_TEMPERATURE,
                    timingText = "아침/저녁 식후 30분",
                ),
                ReadMedication(
                    name = "가상약Q정",
                    dose = "1정",
                    timing = MedicationTiming.WITH_MEAL,
                    needsCheck = setOf(MedicationField.TIME_SLOTS, MedicationField.DAYS),
                    timingText = "식사와 함께",
                ),
                ReadMedication(
                    name = "예시해열정",
                    dose = "1정",
                    timeSlots = setOf(MedicationTimeSlot.AS_NEEDED),
                    timing = MedicationTiming.ANY_TIME,
                    timingText = "열이 날 때",
                ),
            ),
    )

private val SampleReadTime = 2.seconds
private const val UNREADABLE_MESSAGE = "글자를 읽지 못한 가상 결과"
