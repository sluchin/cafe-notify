/*
 * Copyright (c) 2026 Tetsuya Higashi
 *
 * All rights reserved.
 */

package io.github.sluchin.cafenotify

import android.content.Context

/**
 * dp を, 画面の密度に合わせて px にする.
 *
 * @receiver コンテキスト
 * @param value dp
 * @return px
 */
fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
