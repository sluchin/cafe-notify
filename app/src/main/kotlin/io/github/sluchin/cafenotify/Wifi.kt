/*
 * Copyright (c) 2026 Tetsuya Higashi
 *
 * All rights reserved.
 */

package io.github.sluchin.cafenotify

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiManager
import android.net.wifi.WifiNetworkSuggestion
import android.os.Handler
import android.os.Looper
import java.util.concurrent.atomic.AtomicBoolean

/** ログのタグ. */
private const val TAG = "Wifi"

/** Wi-Fi の登録と, 今の Wi-Fi のネットワークを探す. */
object Wifi {
    /**
     * Wi-Fi のネットワーク (SSID) を, 候補として登録する (Android が, 見つけたら自動でつなぐ).
     * Android が, 利用者に許可を求める通知を出すことがある.
     *
     * @param context コンテキスト
     * @param ssid SSID
     * @return 登録の結果 ([WifiManager] の `STATUS_NETWORK_SUGGESTIONS_*`. 登録済みも成功にする)
     */
    fun addSuggestion(
        context: Context,
        ssid: String,
    ): Int {
        val wifi = context.getSystemService(WifiManager::class.java)
        val suggestion = WifiNetworkSuggestion.Builder().setSsid(ssid).build()
        val result = wifi.addNetworkSuggestions(listOf(suggestion))
        return if (result == WifiManager.STATUS_NETWORK_SUGGESTIONS_ERROR_ADD_DUPLICATE) {
            WifiManager.STATUS_NETWORK_SUGGESTIONS_SUCCESS
        } else {
            result
        }.also { AppLog.i(TAG, "Added the network suggestion ($it)") }
    }

    /**
     * 今つながっている Wi-Fi のネットワークを探す.
     *
     * @param context コンテキスト
     * @param timeoutMs 待つ時間 (ms)
     * @param onResult 見つけたネットワーク (なければ, null) を受け取る (呼ぶのは, 1 度だけ. 呼ぶスレッドは
     *   決まらない)
     */
    fun findCurrent(
        context: Context,
        timeoutMs: Long,
        onResult: (Network?) -> Unit,
    ) {
        val connectivity = context.getSystemService(ConnectivityManager::class.java)
        val done = AtomicBoolean(false)
        val callback =
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    if (done.compareAndSet(false, true)) {
                        connectivity.unregisterNetworkCallback(this)
                        onResult(network)
                    }
                }
            }
        val request =
            NetworkRequest
                .Builder()
                .addTransportType(
                    NetworkCapabilities.TRANSPORT_WIFI,
                ).build()
        connectivity.registerNetworkCallback(request, callback)
        Handler(Looper.getMainLooper()).postDelayed({
            if (done.compareAndSet(false, true)) {
                connectivity.unregisterNetworkCallback(callback)
                onResult(null)
            }
        }, timeoutMs)
    }
}
