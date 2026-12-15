package com.youssef.kora.ui.player

/**
 * What the in-app player allows. The page's own hosts are allowed to navigate; everything else is
 * refused instead of leaving the app. Ad and tracker hosts are blocked, media is never blocked, and
 * the page's own scripts are left alone.
 */
object PlayerPolicy {

    private val playerHosts = listOf(
        "ondemand.st", "damitv.st", "90minutes.pro", "fmdtv.com",
        // the media hosts the player page pulls its segments from
        "messi.damitv.st", "cdn.damitv.st",
    )

    private val adHosts = listOf(
        "doubleclick.net", "googlesyndication.com", "googleadservices.com", "adservice.google.com",
        "adnxs.com", "popads.net", "popcash.net", "propellerads.com", "onclickads.net",
        "juicyads.com", "exoclick.com", "trafficjunky.net", "clickadu.com", "hilltopads.net",
        "revcontent.com", "mgid.com", "taboola.com", "outbrain.com", "zedo.com", "adsterra.com",
        "adcash.com", "poptm.com", "pushnami.com", "serving-sys.com", "smartadserver.com",
        "pubmatic.com", "rubiconproject.com", "criteo.com", "adform.net", "casalemedia.com",
        "3lift.com", "openx.net", "yieldmo.com", "sharethrough.com", "teads.tv", "vidoomy.com",
        "aniview.com", "adroll.com", "moatads.com", "doubleverify.com", "adkernel.com",
        "bidswitch.net", "intergient.com", "cloudfront-labs.com", "profitableratecpm.com",
    )

    fun isPlayerHost(host: String): Boolean =
        playerHosts.any { host == it || host.endsWith(".$it") }

    /** Schemes that stay inside the page and never leave the app. */
    fun isInternalScheme(url: String): Boolean =
        url.startsWith("about:") || url.startsWith("data:") || url.startsWith("blob:") ||
            url.startsWith("javascript:")

    fun isAdHost(host: String): Boolean =
        adHosts.any { host == it || host.endsWith(".$it") }

    fun isMedia(url: String): Boolean {
        val path = url.substringBefore('?').lowercase()
        return path.endsWith(".m3u8") || path.endsWith(".ts") || path.endsWith(".mp4") ||
            path.endsWith(".m4s") || path.endsWith(".mpd") || path.endsWith(".key") ||
            path.endsWith(".aac") || path.endsWith(".vtt")
    }

    /** Removes the interstitial frames the ad scripts inject, and nothing else. */
    fun cleanupScript(): String {
        val hosts = adHosts.joinToString(",") { "\"$it\"" }
        return """
        (function(){
          var bad=[$hosts];
          function isBad(u){u=(u||'').toLowerCase();for(var i=0;i<bad.length;i++){if(u.indexOf(bad[i])>-1)return true;}return false;}
          document.querySelectorAll('iframe,ins').forEach(function(el){
            var src=(el.getAttribute('src')||'')+' '+(el.getAttribute('data-src')||'');
            if(isBad(src)){el.remove();}
          });
        })();
        """.trimIndent()
    }
}
