package com.youssef.kora.ui.player

/**
 * The two pieces of Chrome parity that are plain text and can be tested without a device.
 */
object ChromeParityRules {

    /**
     * Chrome's user agent is the WebView's own user agent minus the two markers Android adds to
     * mark a WebView: the "; wv" token and the "Version/4.0" product token. The device's real
     * Android and Chrome versions stay in place; we used to send a fixed string on every phone.
     */
    fun userAgent(raw: String): String =
        raw.replace("; wv", "")
            .replace("Version/4.0 ", "")
            .replace("  ", " ")
            .trim()

    /** The Referer a browser sends when it arrived from the site itself. */
    fun siteReferer(url: String): String? = runCatching {
        val uri = java.net.URI(url)
        val host = uri.host ?: return null
        "${uri.scheme ?: "https"}://$host/"
    }.getOrNull()
}
