/*
 * Copyright (c) 2026 Tetsuya Higashi
 *
 * All rights reserved.
 */

package io.github.sluchin.cafenotify

import android.content.Context
import android.widget.Button
import android.widget.Toast

/**
 * 短い知らせを出す (画面のスレッドから呼ぶ).
 *
 * @receiver コンテキスト
 * @param text 文字
 */
fun Context.toast(text: String) {
    Toast.makeText(this, text, Toast.LENGTH_LONG).show()
}

/**
 * ボタンを作る (文字は, 大文字にしない).
 *
 * @receiver コンテキスト
 * @param label 文字
 * @param onClick 押したときの処理
 * @return ボタン
 */
fun Context.button(
    label: String,
    onClick: () -> Unit,
): Button =
    Button(this).apply {
        text = label
        isAllCaps = false
        setOnClickListener { onClick() }
    }
