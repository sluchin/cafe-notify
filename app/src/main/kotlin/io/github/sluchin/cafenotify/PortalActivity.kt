/*
 * Copyright (c) 2026 Tetsuya Higashi
 *
 * All rights reserved.
 */

package io.github.sluchin.cafenotify

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import io.github.sluchin.cafenotify.core.PROBE_URL
import io.github.sluchin.cafenotify.core.hostOf
import io.github.sluchin.cafenotify.core.safeUrl

/** ログのタグ. */
private const val TAG = "Page"

/** Intent の引数: ネットワークの番号. */
private const val EXTRA_HANDLE = "network"

/** 今の Wi-Fi のネットワークを待つ時間 (ms). */
private const val FIND_WIFI_TIMEOUT_MS = 2000L

/**
 * 店の Wi-Fi の公式の画面 (ポータル) を, そのまま表示する.
 *
 * 規約を読んで, ボタンを押すのは利用者. アプリはボタンを押さず, 何も送らず, ページを書き換えない.
 * キャプティブポータルの Wi-Fi は, 接続するまで通常の通信に使われないので, アプリの通信をそのネットワークに
 * 固定して表示する. 接続できたら画面を閉じる.
 */
class PortalActivity : Activity() {
    private lateinit var web: WebView
    private var watching: ConnectivityManager.NetworkCallback? = null

    private val connectivity: ConnectivityManager
        get() = getSystemService(ConnectivityManager::class.java)

    /**
     * 画面を作り, ネットワークが分かれば表示する.
     *
     * @param savedInstanceState 保存した状態
     */
    @SuppressLint("SetJavaScriptEnabled") // ポータルの同意のボタンは, JavaScript で動く
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.allowFileAccess = false
        web.webViewClient =
            object : WebViewClient() {
                override fun onPageFinished(
                    view: WebView,
                    url: String,
                ) {
                    title = hostOf(url)
                    AppLog.i(TAG, "Showing ${safeUrl(url)}")
                    // 利用者がボタンを押したあと, Android に接続を確かめ直させる
                    connectivity.boundNetworkForProcess?.let {
                        connectivity.reportNetworkConnectivity(it, true)
                    }
                }
            }
        padForSystemBars(web)
        setContentView(web)
        val handle = intent.getLongExtra(EXTRA_HANDLE, 0L)
        if (handle == 0L) {
            Wifi.findCurrent(this, FIND_WIFI_TIMEOUT_MS) { runOnUiThread { open(it) } }
        } else {
            open(Network.fromNetworkHandle(handle))
        }
    }

    /** 通信の固定と, 見張りをやめる. */
    override fun onDestroy() {
        watching?.let { connectivity.unregisterNetworkCallback(it) }
        connectivity.bindProcessToNetwork(null)
        web.destroy()
        super.onDestroy()
    }

    /**
     * ネットワークに通信を固定して, 表示する.
     *
     * @param network Wi-Fi のネットワーク (なければ, null)
     */
    private fun open(network: Network?) {
        if (isDestroyed) {
            return
        }
        if (network == null || !connectivity.bindProcessToNetwork(network)) {
            toast(getString(R.string.no_wifi))
            finish()
            return
        }
        if (isCaptive(network)) {
            watch(network)
            web.loadUrl(PROBE_URL)
        } else {
            toast(getString(R.string.already_online))
            finish()
        }
    }

    /**
     * ネットワークがキャプティブポータルかを返す.
     *
     * @param network ネットワーク
     * @return ポータルなら true
     */
    private fun isCaptive(network: Network): Boolean =
        connectivity
            .getNetworkCapabilities(network)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL) == true

    /**
     * 接続できるのを待つ.
     *
     * @param network 表示しているネットワーク
     */
    private fun watch(network: Network) {
        val callback =
            object : ConnectivityManager.NetworkCallback() {
                override fun onCapabilitiesChanged(
                    changed: Network,
                    capabilities: NetworkCapabilities,
                ) {
                    val validated =
                        capabilities.hasCapability(
                            NetworkCapabilities.NET_CAPABILITY_VALIDATED,
                        )
                    if (changed == network && validated && !isFinishing) {
                        runOnUiThread { connected(network) }
                    }
                }
            }
        val request =
            NetworkRequest
                .Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .build()
        connectivity.registerNetworkCallback(request, callback)
        watching = callback
    }

    /**
     * 接続できたことを記録して, 画面を閉じる.
     *
     * @param network 接続したネットワーク
     */
    private fun connected(network: Network) {
        if (isFinishing) {
            return
        }
        AppLog.i(TAG, "Connected")
        val settings = Settings(this)
        settings.onlineNetwork = network.networkHandle
        settings.lastResult = getString(R.string.connected)
        StatusWidget.refresh(this)
        Notifier.cancel(this)
        toast(getString(R.string.connected))
        finish()
    }

    /** この画面を開く Intent. */
    companion object {
        /**
         * この画面を開く Intent を返す.
         *
         * @param context コンテキスト
         * @param network 表示に使うネットワーク (なければ, 開いたときの Wi-Fi)
         * @return Intent
         */
        fun intent(
            context: Context,
            network: Network? = null,
        ): Intent =
            Intent(context, PortalActivity::class.java)
                .putExtra(EXTRA_HANDLE, network?.networkHandle ?: 0L)
    }
}
