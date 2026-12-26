/*
 * Copyright (c) 2026 Tetsuya Higashi
 *
 * All rights reserved.
 */

package io.github.sluchin.cafenotify

import android.net.Network
import io.github.sluchin.cafenotify.core.HttpHead
import io.github.sluchin.cafenotify.core.PortalHttp
import java.net.HttpURLConnection
import java.net.URL

/** 接続と, 読み込みを待つ時間 (ms). */
private const val TIMEOUT_MS = 10_000

/**
 * 指定した Wi-Fi のネットワークだけを使う通信 (モバイルデータに流さない).
 *
 * @property network Wi-Fi のネットワーク
 */
class NetworkHttp(
    private val network: Network,
) : PortalHttp {
    /**
     * GET で要求して, 応答のコードと `Location` を返す (本文は読まない).
     *
     * @param url URL
     * @return 応答
     * @throws java.io.IOException 通信できないとき
     */
    override fun get(url: String): HttpHead {
        val connection = network.openConnection(URL(url)) as HttpURLConnection
        try {
            connection.instanceFollowRedirects = false
            connection.useCaches = false
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            return HttpHead(connection.responseCode, connection.getHeaderField("Location"))
        } finally {
            connection.disconnect()
        }
    }
}
