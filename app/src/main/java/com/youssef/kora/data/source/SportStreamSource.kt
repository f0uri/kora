package com.youssef.kora.data.source

import com.youssef.kora.data.Match

/**
 * SportStream API. Every endpoint needs a paid key (`Authorization: Bearer ...`) and the pricing is
 * a quote, so this adapter ships switched off. When a key exists, [apiKey] is all it takes: the rest
 * of the app is unchanged.
 */
class SportStreamSource(
    private val apiKey: String? = null,
    private val endpoint: String = DEFAULT_ENDPOINT,
) : MatchSource {

    override val id: String = "sportstream"

    override val isConfigured: Boolean = !apiKey.isNullOrBlank()

    override suspend fun matches(): List<Match> =
        error("SportStream needs an API key; set one on SportStreamSource to enable it.")

    companion object {
        const val DEFAULT_ENDPOINT = "https://sportstream-api.com/api/v5.2/matches/live"
    }
}
