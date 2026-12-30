package com.itdam.app.core.result

import com.itdam.app.core.error.ApiError
import io.ktor.http.HttpStatusCode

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

/** 서버가 없는 기록이라고 거절했는지, 다시 시도해도 성공하지 않음 */
public val ApiResult<*>.isNotFound: Boolean
    get() = this is ApiResult.ServerError && error.code == ApiError.NOT_FOUND

/** 등록한 약 묶음이 있어 [없어요] 답이 거절됐는지, 묶음을 함께 지워야 저장할 수 있음 */
public val ApiResult<*>.isBundlesExist: Boolean
    get() = this is ApiResult.ServerError && error.code == ApiError.BUNDLES_EXIST

/** 고른 날짜가 지나 저장이 거절됐는지, 날짜를 다시 골라야 저장할 수 있음 */
public val ApiResult<*>.isPastDate: Boolean
    get() = this is ApiResult.ServerError && error.code == ApiError.PAST_DATE

/** 응답을 받지 못했거나 서버 앞단에서 끊겨 저장됐는지 알 수 없는 실패인지, 서버가 거절한 요청은 저장되지 않음 */
internal val ApiResult<*>.mayHaveBeenSaved: Boolean
    get() =
        when (this) {
            is ApiResult.Success -> false
            is ApiResult.ServerError -> httpStatus >= HttpStatusCode.InternalServerError.value
            is ApiResult.NetworkError, is ApiResult.UnknownError -> true
        }
