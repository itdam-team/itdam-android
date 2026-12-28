package com.itdam.app.data.remote

import com.itdam.app.core.network.AppJson
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.setBody
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.encodeToJsonElement

/** 비운 칸을 null로 담음, 보내지 않은 칸은 서버가 앞서 저장한 값을 그대로 두어 지워지지 않음 */
internal inline fun <reified T> HttpRequestBuilder.setBodyWithNulls(body: T) {
    setBody<JsonElement>(ExplicitNullJson.encodeToJsonElement(body))
}

internal val ExplicitNullJson = Json(AppJson) { explicitNulls = true }
