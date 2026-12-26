/*
 * Copyright (c) 2026 Tetsuya Higashi
 *
 * All rights reserved.
 */

package io.github.sluchin.cafenotify

import android.content.Context
import android.content.SharedPreferences

/** 設定のファイルの名前. */
private const val PREFS = "settings"

/** 通知するか. */
private const val KEY_NOTIFY = "notify"

/** 最後の結果 (画面に出す文字). */
private const val KEY_LAST_RESULT = "last_result"

/** 見張りを登録した起動の回数. */
private const val KEY_MONITORED_BOOT = "monitored_boot"

/** 最後に同意の画面から接続したネットワーク. */
private const val KEY_ONLINE_NETWORK = "online_network"

/** 接続したネットワークがないときの番号. */
private const val NO_NETWORK = 0L

/**
 * アプリの設定と, 状態.
 *
 * @param context コンテキスト
 */
class Settings(
    context: Context,
) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** 店の Wi-Fi を見つけたら通知するか. */
    var notify: Boolean
        get() = prefs.getBoolean(KEY_NOTIFY, false)
        set(value) = prefs.edit().putBoolean(KEY_NOTIFY, value).apply()

    /** 最後の結果 (日時と, 結果の文字. なければ, null). */
    var lastResult: String?
        get() = prefs.getString(KEY_LAST_RESULT, null)
        set(value) = prefs.edit().putString(KEY_LAST_RESULT, value).apply()

    /** 見張りを登録した起動の回数 (登録していなければ -1). */
    var monitoredBoot: Int
        get() = prefs.getInt(KEY_MONITORED_BOOT, -1)
        set(value) = prefs.edit().putInt(KEY_MONITORED_BOOT, value).apply()

    /** 最後に同意の画面から接続したネットワークの番号 (`Network.getNetworkHandle`. なければ, 0). */
    var onlineNetwork: Long
        get() = prefs.getLong(KEY_ONLINE_NETWORK, NO_NETWORK)
        set(value) = prefs.edit().putLong(KEY_ONLINE_NETWORK, value).apply()

    /**
     * 設定と状態が変わったときに, 呼ぶ関数を登録する.
     *
     * @param listener 呼ぶ関数 (登録をやめるまで参照を持っておくこと)
     */
    fun listen(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    /**
     * [listen] で登録した関数をやめる.
     *
     * @param listener 登録した関数
     */
    fun unlisten(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }
}
