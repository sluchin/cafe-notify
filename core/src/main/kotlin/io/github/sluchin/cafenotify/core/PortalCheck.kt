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
 * つながっている Wi-Fi が, スターバックスのポータルかを確かめる.
 *
 * 確かめの URL のリダイレクト先を見るだけで, ポータルのページは読まず, 何も送らない.
 * 規約への同意と接続は, 利用者がポータルの画面で行う.
 *
 * ポータルの URL (パス) にスターバックスだと分かる文字は出てこないので, リダイレクトの先が
 * 対象のドメイン (既定は `wi2.ne.jp`) ならスターバックスとみなす. 登録する Wi-Fi の SSID
 * (`at_STARBUCKS_Wi2`) 自体がスターバックス専用なので, ドメインだけの判定でよい.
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
            found = isAllowedHost(url, domains)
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
