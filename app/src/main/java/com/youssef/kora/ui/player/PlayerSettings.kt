package com.youssef.kora.ui.player

import android.content.Context

/**
 * The player's one user-controlled switch: whether the app cuts the site's ads.
 *
 * Blocking stays on by default. Off means the WebView is a plain browser for that page: no request
 * filtering at all, so their ads load. That is the trade, and the player screen says so.
 */
class PlayerSettings(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("kora_player", Context.MODE_PRIVATE)

    var blockAds: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_ADS, true)
        set(value) {
            prefs.edit().putBoolean(KEY_BLOCK_ADS, value).apply()
        }

    private companion object {
        const val KEY_BLOCK_ADS = "block_ads"
    }
}
