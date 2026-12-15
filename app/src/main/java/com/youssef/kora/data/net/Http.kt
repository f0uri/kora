package com.youssef.kora.data.net

import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

object Http {
    const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36"

    /**
     * Hard ceilings on every call: 6 s to connect, 8 s to read, 9 s for the whole call. One dead
     * source can never hold a screen hostage.
     */
    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .callTimeout(9, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    /** Header set for the media player, which has to look like a browser to the stream hosts. */
    val streamHeaders: Map<String, String> = mapOf(
        "User-Agent" to USER_AGENT,
        "Referer" to "https://ondemand.st/",
    )
}
