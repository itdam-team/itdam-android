package com.itdam.app.platform

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

/** 지금 인터넷을 쓸 수 있는지 확인 */
internal class NetworkStatus(
    private val context: Context,
) {
    fun isOnline(): Boolean {
        val connectivityManager = context.getSystemService(ConnectivityManager::class.java)
        val capabilities = connectivityManager.getNetworkCapabilities(connectivityManager.activeNetwork)
        return capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
    }
}
