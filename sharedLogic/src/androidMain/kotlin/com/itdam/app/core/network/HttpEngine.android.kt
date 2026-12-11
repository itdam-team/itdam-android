package com.itdam.app.core.network

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp

public actual fun createPlatformHttpEngine(): HttpClientEngine = OkHttp.create()
