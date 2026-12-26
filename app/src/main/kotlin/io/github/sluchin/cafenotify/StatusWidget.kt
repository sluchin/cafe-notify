/*
 * Copyright (c) 2026 Tetsuya Higashi
 *
 * All rights reserved.
 */

package io.github.sluchin.cafenotify

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.view.View
import android.widget.RemoteViews

/** ログのタグ. */
private const val TAG = "Widget"

/**
 * ホーム画面のウィジェット. 最後の状態と, 同意の画面を開くボタンを出す.
 * Wi-Fi のマークは, 同意の画面から接続した Wi-Fi につながっている間だけ出す.
 *
 * 起動の通知 (`BOOT_COMPLETED`) を止める端末でも, ウィジェットの更新は起動のあとに届くことがある.
 * そのため, 更新のときに, 再起動で消えた見張りも登録し直す.
 */
class StatusWidget : AppWidgetProvider() {
    /**
     * 表示を作り, 見張りが抜けていれば始め直す.
     *
     * @param context コンテキスト
     * @param manager ウィジェットの管理
     * @param ids ウィジェットの番号
     */
    override fun onUpdate(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray,
    ) {
        AppLog.i(TAG, "Updating the widget")
        manager.updateAppWidget(ids, views(context))
        PortalMonitor.restore(context)
    }

    /** 表示の更新. */
    companion object {
        /**
         * 置いてある全てのウィジェットの, 最後の結果を出し直す.
         *
         * @param context コンテキスト
         */
        fun refresh(context: Context) {
            AppWidgetManager
                .getInstance(context)
                .updateAppWidget(ComponentName(context, StatusWidget::class.java), views(context))
        }

        /**
         * 同意の画面から接続した Wi-Fi に, 今もつながっているかを返す.
         *
         * @param context コンテキスト
         * @return つながっていれば true (再起動すると番号が使い回されるので, Wi-Fi かも確かめる)
         */
        private fun isOnline(context: Context): Boolean {
            val handle = Settings(context).onlineNetwork
            val capabilities =
                if (handle == 0L) {
                    null
                } else {
                    context
                        .getSystemService(ConnectivityManager::class.java)
                        .getNetworkCapabilities(Network.fromNetworkHandle(handle))
                }
            return capabilities != null &&
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
                !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)
        }

        /**
         * 表示を作る.
         *
         * @param context コンテキスト
         * @return 表示
         */
        private fun views(context: Context): RemoteViews =
            RemoteViews(context.packageName, R.layout.widget_status).apply {
                setTextViewText(
                    R.id.widget_result,
                    Settings(context).lastResult ?: context.getString(R.string.status_none),
                )
                setViewVisibility(
                    R.id.widget_icon,
                    if (isOnline(context)) View.VISIBLE else View.GONE,
                )
                setOnClickPendingIntent(
                    R.id.widget_root,
                    PendingIntent.getActivity(
                        context,
                        0,
                        Intent(context, MainActivity::class.java),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                    ),
                )
                setOnClickPendingIntent(
                    R.id.widget_open,
                    PendingIntent.getActivity(
                        context,
                        0,
                        PortalActivity.intent(context),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                    ),
                )
            }
    }
}
