package com.youssef.kora.data.source

import com.youssef.kora.data.Channel
import com.youssef.kora.data.net.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request

/**
 * The free, official live channels: public playlists that list broadcasters' own free streams.
 * Filtered to the platforms that publish their channels free to air, so this section is not a
 * fixture list and never pretends to be one.
 */
class OfficialChannelsSource(
    private val playlist: String = DEFAULT_PLAYLIST,
) : ChannelSource {

    override val id: String = "official-channels"

    override suspend fun channels(): List<Channel> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(playlist)
            .header("User-Agent", Http.USER_AGENT)
            .build()
        val body = Http.client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code}")
            response.body?.string().orEmpty()
        }
        channelsFrom(body)
    }

    /** Pure so the filter can be tested without the network. */
    fun channelsFrom(playlistText: String): List<Channel> =
        M3uParser.parse(playlistText)
            .mapNotNull { entry ->
                val name = cleanName(entry.name)
                if (!isOfficial(name) || entry.url.isBlank()) return@mapNotNull null
                Channel(id = entry.id.ifBlank { entry.url }, name = name, logo = entry.logo, url = entry.url)
            }
            .distinctBy { it.url }
            .sortedWith(compareBy({ platformRank(it.name) }, { it.name }))
            .take(MAX_CHANNELS)

    private fun cleanName(name: String): String = name
        .replace(qualityTag, " ")
        .replace(bracketTag, " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    private fun isOfficial(name: String): Boolean =
        OFFICIAL_PLATFORMS.any { name.startsWith(it, ignoreCase = true) }

    private fun platformRank(name: String): Int {
        val index = OFFICIAL_PLATFORMS.indexOfFirst { name.startsWith(it, ignoreCase = true) }
        return if (index >= 0) index else OFFICIAL_PLATFORMS.size
    }

    companion object {
        const val DEFAULT_PLAYLIST = "https://iptv-org.github.io/iptv/categories/sports.m3u"
        private const val MAX_CHANNELS = 80

        /** The platforms that publish their own channels free: FIFA+, UEFA.tv, Red Bull TV, the Olympic channel, FIBA. */
        val OFFICIAL_PLATFORMS = listOf("FIFA+", "UEFA", "Red Bull TV", "Olympic", "FIBA")

        private val qualityTag = Regex("""\s*\(\d+[pPkK]\)""")
        private val bracketTag = Regex("""\s*\[[^\]]*]""")
    }
}
