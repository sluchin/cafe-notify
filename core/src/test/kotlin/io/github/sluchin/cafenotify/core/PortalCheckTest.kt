/*
 * Copyright (c) 2026 Tetsuya Higashi
 *
 * All rights reserved.
 */

package io.github.sluchin.cafenotify.core

import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** ポータルのドメイン. */
private val DOMAINS = listOf("wi2.ne.jp")

/** スターバックスのポータルの URL (実際にたどったものと同じ形. パスに, スターバックスだと分かる文字は無い). */
private const val PORTAL = "https://service.wi2.ne.jp/wi2auth/redirect"

/** [PortalCheck] と, URL の扱いのテスト. */
class PortalCheckTest {
    private val requests = mutableListOf<String>()

    /** 応答を順に返して, 要求を記録する通信で, 確かめる. */
    private fun check(vararg responses: HttpHead): CheckResult {
        val queue = ArrayDeque(responses.toList())
        val http =
            PortalHttp { url ->
                requests += url
                queue.removeFirstOrNull() ?: throw IOException("no response")
            }
        return PortalCheck(http, DOMAINS).run()
    }

    /** 204 なら, つながっている. */
    @Test
    fun runReturnsOnlineForNoContent() {
        assertEquals(CheckResult.ONLINE, check(HttpHead(204, null)))
    }

    /** ポータルへのリダイレクトを見つけたら, ポータルは読まずに終える. */
    @Test
    fun runStopsBeforeLoadingThePortal() {
        val first = HttpHead(302, "https://example.com/mid")
        assertEquals(CheckResult.STARBUCKS, check(first, HttpHead(302, PORTAL)))
        assertEquals(listOf(PROBE_URL, "https://example.com/mid"), requests)
    }

    /** たどった先を, クエリを外して順に知らせる (ログに残すため). */
    @Test
    fun runReportsEachHopWithoutTheQuery() {
        val hops = mutableListOf<String>()
        val first = HttpHead(302, "https://example.com/mid?token=secret")
        val http =
            PortalHttp { url ->
                when (url) {
                    PROBE_URL -> first
                    else -> HttpHead(302, "$PORTAL?token=secret")
                }
            }
        assertEquals(CheckResult.STARBUCKS, PortalCheck(http, DOMAINS) { hops += it }.run())
        assertEquals(listOf("https://example.com/mid", PORTAL), hops)
    }

    /** ほかのドメインのポータルは対象にしない. */
    @Test
    fun runReturnsOtherForAnotherPortal() {
        val redirect = HttpHead(302, "http://example.com/portal/")
        assertEquals(CheckResult.OTHER, check(redirect, HttpHead(200, null)))
    }

    /** エラーの応答は, 分からない. */
    @Test
    fun runReturnsOtherForErrorStatus() {
        assertEquals(CheckResult.OTHER, check(HttpHead(500, null)))
    }

    /** `Location` がないか読めなければ, 分からない. */
    @Test
    fun runReturnsOtherForBadRedirect() {
        assertEquals(CheckResult.OTHER, check(HttpHead(302, null)))
        assertEquals(CheckResult.OTHER, check(HttpHead(302, "ftp://example.com/")))
    }

    /** リダイレクトが続いたら, 上限で止める. */
    @Test
    fun runStopsAfterTooManyRedirects() {
        val loop = Array(10) { HttpHead(302, "/next") }
        assertEquals(CheckResult.OTHER, check(*loop))
        assertEquals(6, requests.size)
    }

    /** 通信できないとき. */
    @Test
    fun runReturnsFailedOnError() {
        assertEquals(CheckResult.FAILED, check())
    }

    /** URL の解決, ホスト, ドメインの一覧. */
    @Test
    fun urlHelpers() {
        assertEquals("http://a.example/b", resolveUrl("http://a.example/x", "b"))
        assertNull(resolveUrl("bad", "b"))
        assertEquals("", hostOf("bad"))
        assertTrue(isAllowedHost("https://WI2.ne.jp/", DOMAINS))
        assertTrue(isAllowedHost(PORTAL, DOMAINS))
        // ドメインそのものか, サブドメインかだけを見る ("wi2.ne.jp" を含むだけの, 別のドメインは対象にしない)
        assertFalse(isAllowedHost("https://evilwi2.ne.jp/", DOMAINS))
        assertFalse(isAllowedHost("not a url", DOMAINS))
        assertEquals(listOf("a.jp", "b.jp"), parseDomains(" A.jp, ,b.jp"))
        assertEquals("https://a.example/b", safeUrl("https://a.example/b?q=1#f"))
    }
}
