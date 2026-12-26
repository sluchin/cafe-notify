/*
 * Copyright (c) 2026 Tetsuya Higashi
 *
 * All rights reserved.
 */

package io.github.sluchin.cafenotify

import android.app.Application

/** ログのタグ. */
private const val TAG = "App"

/** アプリ全体の初期化 (画面と, 確かめる仕事 ([CheckWorker]) の両方より先に動く). */
class CafeNotifyApp : Application() {
    /** ログのファイルへの書き込みと, 落ちたときの記録を始める. */
    override fun onCreate() {
        super.onCreate()
        AppLog.init(this)
        AppLog.i(TAG, "Started (${BuildConfig.VERSION_NAME})")
    }
}
