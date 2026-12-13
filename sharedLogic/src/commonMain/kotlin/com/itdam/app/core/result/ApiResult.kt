package com.itdam.app.core.result

import com.itdam.app.core.error.ApiError

/** API 호출 결과, 예외 대신 이 값으로 성공·실패 전달 */
public sealed interface ApiResult<out T> {
    public data class Success<T>(
        public val data: T,
    ) : ApiResult<T>

    /** 서버가 2xx가 아닌 응답을 준 경우 */
    public data class ServerError(
        public val error: ApiError,
        public val httpStatus: Int,
    ) : ApiResult<Nothing>

    /** 연결 실패·시간 초과 등 서버 응답을 받지 못한 경우 */
    public data class NetworkError(
        public val cause: Throwable,
    ) : ApiResult<Nothing>

    /** 응답 파싱 실패 등 그 밖의 경우 */
    public data class UnknownError(
        public val cause: Throwable,
    ) : ApiResult<Nothing>
}

public inline fun <T, R> ApiResult<T>.map(transform: (T) -> R): ApiResult<R> =
    when (this) {
        is ApiResult.Success -> ApiResult.Success(transform(data))
        is ApiResult.ServerError -> this
        is ApiResult.NetworkError -> this
        is ApiResult.UnknownError -> this
    }

public fun <T> ApiResult<T>.getOrNull(): T? = (this as? ApiResult.Success)?.data
