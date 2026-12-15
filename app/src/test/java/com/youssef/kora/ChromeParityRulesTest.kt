package com.youssef.kora

import com.youssef.kora.ui.player.ChromeParityRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChromeParityRulesTest {

    private val webViewUa =
        "Mozilla/5.0 (Linux; Android 14; SM-A546B Build/UP1A.231005.007; wv) " +
            "AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/131.0.6778.135 Mobile Safari/537.36"

    private val chromeUa =
        "Mozilla/5.0 (Linux; Android 14; SM-A546B Build/UP1A.231005.007) " +
            "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.135 Mobile Safari/537.36"

    @Test
    fun `the webview markers are removed and nothing else changes`() {
        assertEquals(chromeUa, ChromeParityRules.userAgent(webViewUa))
    }

    @Test
    fun `a user agent that is already chrome is left alone`() {
        assertEquals(chromeUa, ChromeParityRules.userAgent(chromeUa))
    }

    @Test
    fun `the referer is the origin of the page`() {
        assertEquals(
            "https://ondemand.st/",
            ChromeParityRules.siteReferer("https://ondemand.st/player/hls/?v=542&url=https%3A%2F%2Fx%2Fa.m3u8"),
        )
    }

    @Test
    fun `a url with no host has no referer`() {
        assertNull(ChromeParityRules.siteReferer("about:blank"))
    }
}
