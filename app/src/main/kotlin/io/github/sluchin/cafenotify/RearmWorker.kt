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
import androidx.work.BackoffPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

/** ログのタグ. */
private const val TAG = "Rearm"

/** 仕事の名前 (最後に見つけたネットワークの分だけを残す). */
private const val WORK_NAME = "portal-rearm"

/** 入力: ネットワークの番号 ([Network.getNetworkHandle]). */
private const val KEY_NETWORK = "network"

/** 初めに確かめるまでの時間と, やり直しの間隔の単位 (s). */
private const val DELAY_S = 15L

/**
 * 見張りを登録し直す仕事.
 *
 * `PendingIntent` の見張りは, 1 度の登録につき 1 度しか呼ばれない. 見つけたネットワークがキャプティブポータルで
 * なくなる (接続できたか, 切れた) まで待ってから, 登録し直す. ポータルのままで登録し直すと, すぐに
 * 呼ばれて, 通知を繰り返すため.
 *
 * @param context コンテキスト
 * @param params 仕事の引数
 */
class RearmWorker(
    context: Context,
    params: WorkerParameters,
) : Worker(context, params) {
    /**
     * ネットワークがポータルでなくなっていれば, 登録し直す.
     *
     * @return ポータルのままなら, やり直し
     */
    override fun doWork(): Result {
        val network = Network.fromNetworkHandle(inputData.getLong(KEY_NETWORK, 0L))
        val capabilities =
            applicationContext
                .getSystemService(ConnectivityManager::class.java)
                .getNetworkCapabilities(network)
        val captive =
            capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL) == true
        return when {
            !Settings(applicationContext).notify -> Result.success()
            captive -> Result.retry()
            else -> {
                AppLog.i(TAG, "Monitoring again")
                if (capabilities == null) {
                    Notifier.cancel(applicationContext)
                    StatusWidget.refresh(applicationContext)
                }
                PortalMonitor.start(applicationContext)
                Result.success()
            }
        }
    }

    /** 仕事を頼む関数. */
    companion object {
        /**
         * 登録し直すのを頼む.
         *
         * @param context コンテキスト
         * @param network 見つけたネットワーク
         */
        fun enqueue(
            context: Context,
            network: Network,
        ) {
            val request =
                OneTimeWorkRequestBuilder<RearmWorker>()
                    .setInputData(workDataOf(KEY_NETWORK to network.networkHandle))
                    .setInitialDelay(DELAY_S, TimeUnit.SECONDS)
                    .setBackoffCriteria(BackoffPolicy.LINEAR, DELAY_S, TimeUnit.SECONDS)
                    .build()
            WorkManager
                .getInstance(context)
                .enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)
        }
    }
}
