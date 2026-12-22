package com.ayrashahid.android.gemini

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.delay

class ConnectionManager(private val context: Context) {

    fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    suspend fun backoffBeforeRetry(attempt: Int, maxDelayMs: Long = 8000L): Long {
        val wait = (600L * (1L shl attempt.coerceAtMost(4))).coerceAtMost(maxDelayMs)
        delay(wait)
        return wait
    }
}
