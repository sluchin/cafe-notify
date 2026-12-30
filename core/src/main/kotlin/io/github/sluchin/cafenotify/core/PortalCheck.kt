/*
 * Copyright (c) 2026 Tetsuya Higashi
 *
 * All rights reserved.
 */

package io.github.sluchin.cafenotify.core

import java.io.IOException

/** つながっているかを確かめる URL (つながっていれば 204 を返す. Android と同じ). */
const val PROBE_URL = "http://connectivitycheck.gstatic.com/generate_204"

/** つながっているときの応答のコード. */
private const val NO_CONTENT = 204

/** リダイレクトの応答のコードの最初. */
private const val FIRST_REDIRECT = 300

/** リダイレクトの応答のコードの最後. */
private const val LAST_REDIRECT = 399

/** スターバックスのポータルのパスに含まれる文字. */
private const val STARBUCKS_PATH = "/starbucks/"

/** リダイレクトをたどる数の上限. */
private const val MAX_REDIRECTS = 5

/**
 * HTTP の応答のうち, 判定に使う分.
 *
 * @property status 応答のコード
 * @property location `Location` ヘッダー (なければ, null)
 */
data class HttpHead(
    val status: Int,
    val location: String?,
)

/** 通信. */
fun interface PortalHttp {
    /**
     * GET で要求する (リダイレクトはたどらない).
     *
     * @param url URL
     * @return 応答
     * @throws IOException 通信できないとき
     */
    fun get(url: String): HttpHead
}

/** 確かめた結果. */
enum class CheckResult {
    /** スターバックスのポータルがある. */
    STARBUCKS,

    /** ログインしなくても, つながっている. */
    ONLINE,

    /** スターバックスではないポータルか, 分からない応答. */
    OTHER,

    /** 通信できない. */
    FAILED,
}

/**
 * URL がスターバックスのポータルかを返す.
 *
 * @param url URL
 * @param domains ポータルのドメイン (小文字)
 * @return スターバックスのポータルなら true
 */
fun isStarbucksPortal(
    url: String,
    domains: List<String>,
): Boolean = isAllowedHost(url, domains) && safeUrl(url).contains(STARBUCKS_PATH)

/**
 * つながっている Wi-Fi が, スターバックスのポータルかを確かめる.
 *
 * 確かめの URL のリダイレクト先を見るだけで, ポータルのページは読まず, 何も送らない.
 * 規約への同意と接続は, 利用者がポータルの画面で行う.
 *
 * @property http 通信
 * @property domains ポータルのドメイン
 * @property onHop たどった先 (クエリとフラグメントを外した URL) を, 順に受け取る (ログに残すため)
 */
class PortalCheck(
    private val http: PortalHttp,
    private val domains: List<String>,
    private val onHop: (String) -> Unit = {},
) {
    /**
     * 確かめる.
     *
     * @return 結果
     */
    fun run(): CheckResult =
        try {
            follow()
        } catch (_: IOException) {
            CheckResult.FAILED
        }

    /**
     * ポータルに着くまで, リダイレクトをたどる.
     *
     * @return 結果
     */
    private fun follow(): CheckResult {
        var url = PROBE_URL
        var response = http.get(url)
        if (response.status == NO_CONTENT) {
            return CheckResult.ONLINE
        }
        var count = 0
        var found = false
        while (!found && count < MAX_REDIRECTS && isRedirect(response)) {
            val target = response.location?.let { resolveUrl(url, it) } ?: break
            url = target
            onHop(safeUrl(url))
            count++
            found = isStarbucksPortal(url, domains)
            if (!found) {
                response = http.get(url)
            }
        }
        return if (found) CheckResult.STARBUCKS else CheckResult.OTHER
    }

    /**
     * リダイレクトの応答かを返す.
     *
     * @param response 応答
     * @return リダイレクトなら true
     */
    private fun isRedirect(response: HttpHead): Boolean =
        response.status in FIRST_REDIRECT..LAST_REDIRECT
}
