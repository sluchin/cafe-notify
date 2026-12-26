/*
 * Copyright (c) 2026 Tetsuya Higashi
 *
 * All rights reserved.
 */

package io.github.sluchin.cafenotify

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build

/** ログのタグ. */
private const val TAG = "Monitor"

/**
 * キャプティブポータルの Wi-Fi を見張る. つながると, システムが [NetworkReceiver] を呼ぶ
 * (アプリが動いていなくても). 端末の再起動と, アプリの更新で消えるので, [BootReceiver] が登録し直す.
 * 呼ばれるのは 1 度の登録につき 1 度だけなので, 呼ばれたあとは [RearmWorker] が登録し直す.
 */
object PortalMonitor {
    /**
     * 見張りを始める (登録し直しても 1 つだけ).
     *
     * @param context コンテキスト
     */
    fun start(context: Context) {
        register(context)
        RestoreJobService.schedule(context)
    }

    /**
     * 通知する設定なのに, 再起動や強制停止で見張りが抜けていれば, 始め直す.
     *
     * @param context コンテキスト
     */
    fun restore(context: Context) {
        val missing =
            !RestoreJobService.isRegistered(context) || !RestoreJobService.isScheduled(context)
        if (Settings(context).notify && missing) {
            start(context)
        }
    }

    /**
     * ネットワークの見張りだけを登録する (ジョブは変えない. ジョブの中から呼ぶ).
     *
     * @param context コンテキスト
     */
    fun register(context: Context) {
        val request =
            NetworkRequest
                .Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)
                .build()
        connectivity(context).registerNetworkCallback(request, pendingIntent(context))
        Settings(context).monitoredBoot = RestoreJobService.bootCount(context)
        AppLog.i(TAG, "Started monitoring")
    }

    /**
     * 見張りをやめる.
     *
     * @param context コンテキスト
     */
    fun stop(context: Context) {
        try {
            connectivity(context).unregisterNetworkCallback(pendingIntent(context))
        } catch (_: IllegalArgumentException) {
            // 登録していなかった
        }
        RestoreJobService.cancel(context)
        AppLog.i(TAG, "Stopped monitoring")
    }

    /**
     * システムが送る Intent (ネットワークは, システムが extras に入れるので, 変えられるようにする).
     *
     * @param context コンテキスト
     * @return Intent
     */
    private fun pendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, NetworkReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
        )

    /**
     * ConnectivityManager を返す.
     *
     * @param context コンテキスト
     * @return ConnectivityManager
     */
    private fun connectivity(context: Context): ConnectivityManager =
        context.getSystemService(ConnectivityManager::class.java)
}

/** キャプティブポータルの Wi-Fi につながったときに, 確かめる仕事を頼む. */
class NetworkReceiver : BroadcastReceiver() {
    /**
     * 確かめる仕事を頼む.
     *
     * @param context コンテキスト
     * @param intent ネットワーク ([ConnectivityManager.EXTRA_NETWORK]) を含む Intent
     */
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val network =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(ConnectivityManager.EXTRA_NETWORK, Network::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(ConnectivityManager.EXTRA_NETWORK)
            }
        if (network == null) {
            AppLog.w(TAG, "No network in the intent")
            return
        }
        AppLog.i(TAG, "Found a captive portal")
        CheckWorker.enqueue(context, network)
        RearmWorker.enqueue(context, network)
    }
}

/** 端末の起動と, アプリの更新のあとに, 見張りを登録し直す. */
class BootReceiver : BroadcastReceiver() {
    /**
     * 通知する設定なら, 見張りを始める.
     *
     * @param context コンテキスト
     * @param intent 起動か, 更新の Intent
     */
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }
        val notify = Settings(context).notify
        AppLog.i(TAG, "Received ${intent.action} (notify=$notify)")
        if (notify) {
            PortalMonitor.start(context)
        }
    }
}
