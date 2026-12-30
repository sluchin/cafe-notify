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
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import io.github.sluchin.cafenotify.core.CheckResult
import io.github.sluchin.cafenotify.core.PortalCheck
import io.github.sluchin.cafenotify.core.parseDomains

/** ログのタグ. */
private const val TAG = "Check"

/** 仕事の名前 (同時に 1 つだけ動かす). */
private const val WORK_NAME = "portal-check"

/** 入力: ネットワークの番号 ([Network.getNetworkHandle]). */
private const val KEY_NETWORK = "network"

/**
 * 見つけたキャプティブポータルがスターバックスのものかを確かめて, 通知する仕事.
 *
 * @param context コンテキスト
 * @param params 仕事の引数
 */
class CheckWorker(
    context: Context,
    params: WorkerParameters,
) : Worker(context, params) {
    /**
     * 確かめて, スターバックスなら通知する.
     *
     * @return いつも成功 (次に Wi-Fi につながったときに, また動く)
     */
    override fun doWork(): Result {
        val network = Network.fromNetworkHandle(inputData.getLong(KEY_NETWORK, 0L))
        val capabilities =
            applicationContext
                .getSystemService(ConnectivityManager::class.java)
                .getNetworkCapabilities(network)
        val captive =
            capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL) == true
        if (captive) {
            val hops = mutableListOf<String>()
            val result =
                PortalCheck(NetworkHttp(network), parseDomains(BuildConfig.PORTAL_DOMAINS)) {
                    hops += it
                }.run()
            AppLog.i(TAG, "Checked the portal: $result (${hops.joinToString(" -> ")})")
            if (result == CheckResult.STARBUCKS) {
                val text = applicationContext.getString(R.string.found)
                Settings(applicationContext).lastResult = text
                StatusWidget.refresh(applicationContext)
                Notifier.show(applicationContext, text, network)
            }
        }
        return Result.success()
    }

    /** 仕事を頼む関数. */
    companion object {
        /**
         * 確かめるのを頼む (同じ仕事が動いていれば, 頼まない).
         *
         * @param context コンテキスト
         * @param network Wi-Fi のネットワーク
         */
        fun enqueue(
            context: Context,
            network: Network,
        ) {
            val request =
                OneTimeWorkRequestBuilder<CheckWorker>()
                    .setInputData(workDataOf(KEY_NETWORK to network.networkHandle))
                    .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                    .build()
            WorkManager
                .getInstance(context)
                .enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.KEEP, request)
        }
    }
}
