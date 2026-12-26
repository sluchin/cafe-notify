/*
 * Copyright (c) 2026 Tetsuya Higashi
 *
 * All rights reserved.
 */

package io.github.sluchin.cafenotify

import android.annotation.SuppressLint
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.provider.Settings.Global

/** ログのタグ. */
private const val TAG = "Restore"

/** ジョブの番号 (WorkManager が使う番号と重ならない, 負の値). */
private const val JOB_ID = -1001

// ジョブの番号は負の値で, WorkManager が使う 0 以上の番号と重ならないので, 範囲の指定は要らない

/**
 * 再起動で消えた見張りを登録し直す, 定期のジョブ.
 *
 * 起動の通知 (`BOOT_COMPLETED`) が [BootReceiver] に届かない端末があるため, 再起動をまたいで残るジョブでも
 * 登録し直す. 登録し直すのは, 起動につき 1 度だけ.
 */
@SuppressLint("SpecifyJobSchedulerIdRange")
class RestoreJobService : JobService() {
    /**
     * この起動でまだ登録していなければ, 登録する.
     *
     * @param params ジョブの引数
     * @return 仕事は終わっているので false
     */
    override fun onStartJob(params: JobParameters): Boolean {
        if (Settings(this).notify && !isRegistered(this)) {
            AppLog.i(TAG, "Restoring the monitor after a reboot")
            PortalMonitor.register(this)
        }
        // Wi-Fi が切れても知らせは来ないので, ここでウィジェットのマークを消す
        StatusWidget.refresh(this)
        return false
    }

    /**
     * 中断されても, やり直さない (次の回に動く).
     *
     * @param params ジョブの引数
     * @return false
     */
    override fun onStopJob(params: JobParameters): Boolean = false

    /** ジョブの登録と, 状態の確認. */
    companion object {
        /**
         * 起動の回数.
         *
         * @param context コンテキスト
         * @return 回数
         */
        fun bootCount(context: Context): Int =
            Global.getInt(context.contentResolver, Global.BOOT_COUNT, 0)

        /**
         * この起動で, 見張りを登録したかを返す.
         *
         * @param context コンテキスト
         * @return 登録したなら true
         */
        fun isRegistered(context: Context): Boolean =
            Settings(context).monitoredBoot == bootCount(context)

        /**
         * ジョブが登録されているかを返す (強制停止で消える).
         *
         * @param context コンテキスト
         * @return 登録されていれば true
         */
        fun isScheduled(context: Context): Boolean =
            scheduler(context).getPendingJob(JOB_ID) != null

        /**
         * ジョブを登録する (再起動をまたいで残る).
         *
         * @param context コンテキスト
         */
        fun schedule(context: Context) {
            val job =
                JobInfo
                    .Builder(JOB_ID, ComponentName(context, RestoreJobService::class.java))
                    .setPeriodic(JobInfo.getMinPeriodMillis())
                    .setPersisted(true)
                    .build()
            scheduler(context).schedule(job)
        }

        /**
         * ジョブをやめる.
         *
         * @param context コンテキスト
         */
        fun cancel(context: Context) {
            scheduler(context).cancel(JOB_ID)
        }

        /**
         * JobScheduler を返す.
         *
         * @param context コンテキスト
         * @return JobScheduler
         */
        private fun scheduler(context: Context): JobScheduler =
            context.getSystemService(JobScheduler::class.java)
    }
}
