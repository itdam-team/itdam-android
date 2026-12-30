package com.itdam.app.core.result

import com.itdam.app.core.error.ApiError
import com.itdam.app.core.network.AppJson
import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import io.ktor.util.reflect.TypeInfo
import io.ktor.util.reflect.typeInfo
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import kotlinx.serialization.json.Json

/**
 * 요청을 실행하고 결과를 [ApiResult]로 변환
 *
 * ```
 * val result: ApiResult<Foo> = safeApiCall { client.get("foo") }
 * ```
 *
 * - 2xx → [ApiResult.Success] (T가 Unit이면 본문을 읽지 않음)
 * - 그 외 상태 → [ApiResult.ServerError], 본문이 공통 에러 형식이 아니면 code가 "HTTP_상태코드"
 * - 연결 실패·시간 초과 → [ApiResult.NetworkError]
 * - 그 밖의 예외(응답 파싱 실패 등) → [ApiResult.UnknownError]
 * - 코루틴 취소는 그대로 다시 던짐
 */
public suspend inline fun <reified T> safeApiCall(
    json: Json = AppJson,
    noinline request: suspend () -> HttpResponse,
): ApiResult<T> = safeApiCall(typeInfo<T>(), json, request)

@PublishedApi
internal suspend fun <T> safeApiCall(
    typeInfo: TypeInfo,
    json: Json,
    request: suspend () -> HttpResponse,
): ApiResult<T> =
    try {
        val response = request()
        if (response.status.isSuccess()) {
            @Suppress("UNCHECKED_CAST")
            val data = if (typeInfo.type == Unit::class) Unit as T else response.body<T>(typeInfo)
            ApiResult.Success(data)
        } else {
            ApiResult.ServerError(
                error = response.parseApiError(json),
                httpStatus = response.status.value,
            )
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        // 시간 초과(HttpRequestTimeoutException 등)도 IOException의 하위 타입
        ApiResult.NetworkError(e)
    } catch (e: Throwable) {
        ApiResult.UnknownError(e)
    }

private suspend fun HttpResponse.parseApiError(json: Json): ApiError =
    try {
        json.decodeFromString(ApiError.serializer(), bodyAsText())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        ApiError.fallback(status.value)
    }
