/*
 * Copyright (c) 2026 Tetsuya Higashi
 *
 * All rights reserved.
 */

package io.github.sluchin.cafenotify.core

import java.net.MalformedURLException
import java.net.URL

/**
 * 相対 URL を, ページの URL で解決する.
 *
 * @param base ページの URL
 * @param ref 相対 URL か, 絶対 URL
 * @return 絶対 URL (http か https でなければ, 読めなければ, null)
 */
fun resolveUrl(
    base: String,
    ref: String,
): String? =
    try {
        URL(
            URL(base),
            ref.trim(),
        ).takeIf { it.protocol == "http" || it.protocol == "https" }?.toString()
    } catch (_: MalformedURLException) {
        null
    }

/**
 * URL のホストを返す (ログに書くため. パスと, クエリ (端末の情報が入ることがある) は返さない).
 *
 * @param url URL
 * @return ホスト (読めなければ空)
 */
fun hostOf(url: String): String =
    try {
        URL(url).host.lowercase()
    } catch (_: MalformedURLException) {
        ""
    }

/**
 * ログに書いてよい形にする (クエリとフラグメントを外した URL. 端末の情報が入ることがあるので外す).
 *
 * @param url URL
 * @return クエリとフラグメントを外した URL
 */
fun safeUrl(url: String): String = url.substringBefore('?').substringBefore('#')

/**
 * 通知の対象のホストかを返す. ドメインそのものか, そのサブドメインならよい.
 *
 * @param url URL
 * @param domains 対象のドメイン (小文字)
 * @return 対象なら true
 */
fun isAllowedHost(
    url: String,
    domains: List<String>,
): Boolean {
    val host = hostOf(url)
    return host.isNotEmpty() && domains.any { host == it || host.endsWith(".$it") }
}

/**
 * コンマ区切りのドメインを, 一覧にする (前後の空白と, 空のものを除き, 小文字にする).
 *
 * @param text コンマ区切りのドメイン (`wi2.ne.jp, example.com`)
 * @return ドメインの一覧
 */
fun parseDomains(text: String): List<String> =
    text.split(',').map { it.trim().lowercase() }.filter { it.isNotEmpty() }
