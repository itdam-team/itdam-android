package com.itdam.app.domain.repository

import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.EnvelopeReading
import kotlinx.datetime.LocalDate

/** 약봉투 사진의 글자 읽기 */
public interface EnvelopeReadRepository {
    /**
     * 약봉투 사진을 서버로 보내 글자를 읽음, 다 읽을 때까지 기다렸다가 결과를 돌려줌
     * 기다리는 코루틴이 취소되면 읽기도 그만둠
     * 글자를 읽지 못했을 때와 약봉투가 아닐 때는 성공이 아닌 결과를 돌려줌
     *
     * @param image JPEG 사진, 로그에 남기지 않음
     * @param capturedOn 찍거나 고른 날
     */
    public suspend fun readEnvelope(
        image: ByteArray,
        capturedOn: LocalDate,
    ): ApiResult<EnvelopeReading>
}
