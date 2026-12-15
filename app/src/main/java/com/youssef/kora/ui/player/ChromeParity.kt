package com.youssef.kora.ui.player

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient

/**
 * Makes the in-app player page look, to the site, like a stock Chrome tab on this same phone.
 *
 * Every line below is a setting where our WebView used to differ from Chrome. The differences were
 * not deliberate design choices; they were defaults nobody had matched up. Anything the page can
 * detect about its host is now what Chrome would show it.
 */
object ChromeParity {

    /**
     * Chrome's own user agent is the WebView's user agent without the two markers Android adds to
     * mark a WebView: the "; wv" token and the "Version/4.0" product token. Keeping the device's
     * real Android version and real Chrome version matters too: we used to send a fixed
     * "Android 14 / Chrome 120" string on every phone.
     */
    fun userAgent(raw: String): String = ChromeParityRules.userAgent(raw)

    fun deviceUserAgent(context: Context): String = userAgent(WebSettings.getDefaultUserAgent(context))

    /** The origin of [url], as a Referer a browser would send when it arrived from the site itself. */
    fun siteReferer(url: String): String? = ChromeParityRules.siteReferer(url)

    @SuppressLint("SetJavaScriptEnabled")
    fun configure(webView: WebView, onPopup: (String) -> Unit) {
        val settings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.databaseEnabled = true
        settings.mediaPlaybackRequiresUserGesture = false
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true
        settings.cacheMode = WebSettings.LOAD_DEFAULT
        // Chrome lets an https page keep its passive mixed content; WebView refuses it by default.
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        // Chrome opens window.open() targets. We render them in this same WebView, never elsewhere,
        // so a page that starts its player in a popup still plays inside the app.
        settings.setSupportMultipleWindows(true)
        settings.javaScriptCanOpenWindowsAutomatically = true
        settings.userAgentString = deviceUserAgent(webView.context)
        // Chrome accepts third-party cookies; WebView blocks them unless told otherwise.
        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(webView, true)
        }
        webView.webChromeClient = object : android.webkit.WebChromeClient() {
            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: android.os.Message?,
            ): Boolean {
                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                val catcher = popupCatcher(view?.context ?: return false, onPopup)
                transport.webView = catcher
                resultMsg.sendToTarget()
                return true
            }
        }
    }

    /** A throwaway WebView whose only job is to hand back the URL a popup asked for. */
    @SuppressLint("SetJavaScriptEnabled")
    private fun popupCatcher(context: Context, onPopup: (String) -> Unit): WebView =
        WebView(context).apply {
            settings.javaScriptEnabled = true
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    onPopup(request.url.toString())
                    return true
                }
            }
        }

    /** Loads [url] with the Referer a browser would send after arriving from the site. */
    fun load(webView: WebView, url: String) {
        val referer = siteReferer(url)
        if (referer == null) webView.loadUrl(url) else webView.loadUrl(url, mapOf("Referer" to referer))
    }
}
