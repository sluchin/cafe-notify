/*
 * Copyright (c) 2026 Tetsuya Higashi
 *
 * All rights reserved.
 */

package io.github.sluchin.cafenotify

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.Menu
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView

/** 余白 (dp). */
private const val GAP_DP = 12

/**
 * 主な画面. 最後の結果と, 操作 (通知, Wi-Fi の登録, 同意の画面を開く) を出す.
 */
class MainActivity : Activity() {
    private val main = Handler(Looper.getMainLooper())
    private lateinit var settings: Settings
    private lateinit var status: TextView

    /** 最後の結果が変わったら, 出し直す (確かめる仕事は, 別に動く). */
    private val onChange =
        SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> main.post { showStatus() } }

    /**
     * 画面を作る.
     *
     * @param savedInstanceState 保存した状態
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        settings = Settings(this)
        status = TextView(this)
        val content =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                addView(
                    TextView(this@MainActivity).apply { text = getString(R.string.status_title) },
                )
                addView(status)
                addView(createNotifySwitch())
                addView(
                    button(
                        getString(R.string.add_suggestion, BuildConfig.SSID),
                    ) { addSuggestion() },
                )
                addView(
                    button(getString(R.string.ignore_battery_optimization)) {
                        ignoreBatteryOptimization()
                    },
                )
                addView(
                    button(getString(R.string.open_page)) {
                        startActivity(PortalActivity.intent(this@MainActivity))
                    },
                )
            }
        val root = ScrollView(this).apply { addView(content) }
        padForSystemBars(root)
        setContentView(root)
        requestNotificationPermission()
    }

    /** 画面に戻ったら, 結果を出し直して変化を見る. */
    override fun onResume() {
        super.onResume()
        settings.listen(onChange)
        showStatus()
        PortalMonitor.restore(this)
        StatusWidget.refresh(this)
    }

    /** 画面を離れたら変化を見るのをやめる. */
    override fun onPause() {
        settings.unlisten(onChange)
        super.onPause()
    }

    /**
     * メニュー (Log) を作る.
     *
     * @param menu メニュー
     * @return 出すなら true
     */
    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menu.add(R.string.menu_log).setOnMenuItemClickListener {
            startActivity(Intent(this, LogActivity::class.java))
            true
        }
        return true
    }

    /** 最後の結果を出す. */
    private fun showStatus() {
        status.text = settings.lastResult ?: getString(R.string.status_none)
        status.setPadding(0, 0, 0, dp(GAP_DP))
    }

    /**
     * 通知するかの切り替えを作る. 入れると, キャプティブポータルの Wi-Fi を見張る.
     *
     * @return 切り替え
     */
    @Suppress("DEPRECATION")
    private fun createNotifySwitch(): Switch =
        Switch(this).apply {
            text = getString(R.string.notify_switch)
            isChecked = settings.notify
            setOnCheckedChangeListener { _, checked ->
                settings.notify = checked
                if (checked) {
                    PortalMonitor.start(this@MainActivity)
                } else {
                    PortalMonitor.stop(this@MainActivity)
                }
            }
        }

    /** Wi-Fi のネットワーク (SSID) を, 候補として登録する. */
    private fun addSuggestion() {
        val result = Wifi.addSuggestion(this, BuildConfig.SSID)
        if (result == WifiManager.STATUS_NETWORK_SUGGESTIONS_SUCCESS) {
            toast(getString(R.string.suggestion_added))
        } else {
            toast(getString(R.string.suggestion_error, result))
        }
    }

    /**
     * 電池の最適化の対象から外すよう頼む (機種の省電力機能で, 見張りが止められないように).
     * 既に外れていれば, システムの画面は出さない.
     *
     * Google Play の規約で制限される使い方だが, このアプリは Play では配らないので問題ない.
     */
    @SuppressLint("BatteryLife")
    private fun ignoreBatteryOptimization() {
        if (getSystemService(
                PowerManager::class.java,
            ).isIgnoringBatteryOptimizations(packageName)
        ) {
            toast(getString(R.string.battery_optimization_already_ignored))
            return
        }
        startActivity(
            Intent(
                android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:$packageName"),
            ),
        )
    }
}
