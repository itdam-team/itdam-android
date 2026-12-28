package com.itdam.app.core.network

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.http.HttpMethod
import okhttp3.Interceptor
import okhttp3.MediaType
import okhttp3.RequestBody
import okhttp3.Response
import okio.BufferedSink

public actual fun createPlatformHttpEngine(): HttpClientEngine = OkHttp.create { addInterceptor(SinglePostInterceptor) }

/**
 * POST 요청을 한 번만 보냄
 * OkHttp는 응답을 받기 전에 연결이 끊기면 요청을 스스로 다시 보내, 이미 저장된 등록이 여러 번 저장될 수 있음
 */
private object SinglePostInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val body = request.body
        if (request.method != HttpMethod.Post.value || body == null) return chain.proceed(request)
        return chain.proceed(request.newBuilder().post(OneShotRequestBody(body)).build())
    }
}

/** 보내기 시작하면 다시 보내지 않는 본문, 서버에 연결하지 못했을 때는 다른 주소로 다시 연결할 수 있음 */
private class OneShotRequestBody(
    private val body: RequestBody,
) : RequestBody() {
    override fun contentType(): MediaType? = body.contentType()

    override fun contentLength(): Long = body.contentLength()

    override fun isOneShot(): Boolean = true

    override fun writeTo(sink: BufferedSink) {
        body.writeTo(sink)
    }
}
