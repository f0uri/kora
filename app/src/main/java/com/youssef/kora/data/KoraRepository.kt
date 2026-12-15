package com.youssef.kora.data

import com.youssef.kora.data.source.ChannelSource
import com.youssef.kora.data.source.DamiTvSource
import com.youssef.kora.data.source.MatchSource
import com.youssef.kora.data.source.OfficialChannelsSource
import com.youssef.kora.data.source.SportStreamSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeout

/**
 * The one place the app asks for data. Sources are tried in order; the first one that answers wins.
 * Whatever was fetched last is kept, so a dead network shows the last good list with a quiet notice
 * instead of an empty screen.
 */
class KoraRepository(
    private val matchSources: List<MatchSource> = defaultMatchSources(),
    private val channelSources: List<ChannelSource> = defaultChannelSources(),
) {

    data class Load<T>(
        val items: T,
        val failed: Boolean = false,
        val stale: Boolean = false,
        val error: String? = null,
    )

    private var cachedMatches: List<Match> = emptyList()
    private var cachedChannels: List<Channel> = emptyList()

    suspend fun loadMatches(): Load<List<Match>> {
        val sources = matchSources.filter { it.isConfigured }
        var lastError: String? = null
        for (source in sources) {
            try {
                val items = withTimeout(CALL_BUDGET_MS) { source.matches() }
                if (items.isNotEmpty()) {
                    cachedMatches = items
                    return Load(items)
                }
                lastError = "${source.id}: empty"
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Throwable) {
                lastError = "${source.id}: ${failure.message ?: failure.javaClass.simpleName}"
            }
        }
        return Load(
            items = cachedMatches,
            failed = true,
            stale = cachedMatches.isNotEmpty(),
            error = lastError ?: "no source configured",
        )
    }

    suspend fun loadChannels(): Load<List<Channel>> {
        val sources = channelSources.filter { it.isConfigured }
        var lastError: String? = null
        for (source in sources) {
            try {
                val items = withTimeout(CALL_BUDGET_MS) { source.channels() }
                if (items.isNotEmpty()) {
                    cachedChannels = items
                    return Load(items)
                }
                lastError = "${source.id}: empty"
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Throwable) {
                lastError = "${source.id}: ${failure.message ?: failure.javaClass.simpleName}"
            }
        }
        return Load(
            items = cachedChannels,
            failed = true,
            stale = cachedChannels.isNotEmpty(),
            error = lastError ?: "no source configured",
        )
    }

    companion object {
        /** Two calls back to back must still fit inside a screen's patience. */
        private const val CALL_BUDGET_MS = 12_000L

        fun defaultMatchSources(): List<MatchSource> = listOf(
            DamiTvSource(),
            SportStreamSource(),
        )

        fun defaultChannelSources(): List<ChannelSource> = listOf(
            OfficialChannelsSource(),
        )
    }
}
