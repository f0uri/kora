package com.youssef.kora.data.source

import com.youssef.kora.data.Match
import com.youssef.kora.data.StreamKind
import com.youssef.kora.data.StreamLink
import com.youssef.kora.data.net.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Request
import java.net.URLDecoder

/**
 * The match feed. A free public JSON endpoint, no key and no account: categories, each with the
 * matches in it, each match with its league, teams, kick-off and the feeds that carry it.
 */
class DamiTvSource(
    private val endpoint: String = DEFAULT_ENDPOINT,
) : MatchSource {

    override val id: String = "damitv"

    override suspend fun matches(): List<Match> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(endpoint)
            .header("User-Agent", Http.USER_AGENT)
            .build()
        Http.client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code}")
            val body = response.body?.string().orEmpty()
            if (body.isEmpty()) error("empty body")
            DamiTvParser.parse(body)
        }
    }

    companion object {
        const val DEFAULT_ENDPOINT = "https://ondemand.st/papi/api/streams"
    }
}

@Serializable
data class StreamsEnvelope(
    val success: Boolean = false,
    val streams: List<CategoryDto> = emptyList(),
)

@Serializable
data class CategoryDto(
    val category: String = "",
    val streams: List<MatchDto> = emptyList(),
)

@Serializable
data class MatchDto(
    val id: String = "",
    val name: String = "",
    val poster: String? = null,
    @SerialName("starts_at") val startsAt: Long = 0,
    @SerialName("ends_at") val endsAt: Long = 0,
    val status: String = "",
    val league: String? = null,
    val teams: TeamsDto? = null,
    val viewers: Int = 0,
    val sources: List<FeedDto> = emptyList(),
    val embed: String? = null,
    val iframe: String? = null,
)

@Serializable
data class TeamsDto(val home: TeamDto? = null, val away: TeamDto? = null)

@Serializable
data class TeamDto(val name: String = "", val badge: String? = null)

@Serializable
data class FeedDto(
    val id: String = "",
    val name: String = "",
    val embed: String = "",
)

/**
 * Turns the feed's JSON into [Match]es. Kept separate from the network call so the parsing rules
 * (team names, feed extraction, de-duplication) can be tested against a captured response.
 */
object DamiTvParser {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    fun parse(raw: String): List<Match> {
        val envelope = json.decodeFromString(StreamsEnvelope.serializer(), raw)
        if (!envelope.success) return emptyList()
        return envelope.streams
            .filter { it.category.equals(FOOTBALL, ignoreCase = true) }
            .flatMap { it.streams }
            .mapNotNull(::toMatch)
            .distinctBy { it.id }
            .sortedBy { it.startsAtSeconds }
    }

    private fun toMatch(dto: MatchDto): Match? {
        if (dto.id.isBlank()) return null
        val home = dto.teams?.home?.name?.trim().orEmpty().ifBlank { splitName(dto.name)?.first.orEmpty() }
        val away = dto.teams?.away?.name?.trim().orEmpty().ifBlank { splitName(dto.name)?.second.orEmpty() }
        val title = dto.name.trim()
        if (home.isBlank() || away.isBlank()) {
            if (title.isBlank()) return null
        }
        return Match(
            id = dto.id,
            league = dto.league?.trim().orEmpty().ifBlank { UNKNOWN_LEAGUE },
            home = home.ifBlank { title },
            away = away.ifBlank { "" },
            homeBadge = dto.teams?.home?.badge?.takeIf { it.isNotBlank() },
            awayBadge = dto.teams?.away?.badge?.takeIf { it.isNotBlank() },
            startsAtSeconds = dto.startsAt,
            endsAtSeconds = dto.endsAt,
            isLive = dto.status.equals("live", ignoreCase = true),
            viewers = dto.viewers.coerceAtLeast(0),
            poster = dto.poster?.takeIf { it.isNotBlank() },
            streams = feeds(dto),
        )
    }

    private fun splitName(name: String): Pair<String, String>? {
        val separators = listOf(" vs. ", " vs ", " v ", " - ")
        for (separator in separators) {
            val index = name.indexOf(separator, ignoreCase = true)
            if (index > 0) {
                val home = name.substring(0, index).trim()
                val away = name.substring(index + separator.length).trim()
                if (home.isNotEmpty() && away.isNotEmpty()) return home to away
            }
        }
        return null
    }

    /**
     * The feed's own player links carry the media URL in a query parameter. When it is there we play
     * it directly; when it is not, the player page itself is the fallback. Labels are positional so
     * the interface never names the provider.
     */
    fun feeds(dto: MatchDto): List<StreamLink> {
        val direct = mutableListOf<StreamLink>()
        val pages = mutableListOf<StreamLink>()
        dto.sources.forEach { feed ->
            val url = feed.embed.trim()
            if (url.isEmpty()) return@forEach
            val media = mediaUrl(url)
            if (media != null) {
                direct += StreamLink(id = feed.id.ifBlank { "h${direct.size}" }, label = "", kind = StreamKind.HLS, url = media)
            } else if (url.startsWith("http")) {
                pages += StreamLink(id = feed.id.ifBlank { "e${pages.size}" }, label = "", kind = StreamKind.EMBED, url = url)
            }
        }
        val page = dto.embed ?: dto.iframe
        if (pages.isEmpty() && !page.isNullOrBlank() && page.startsWith("http")) {
            pages += StreamLink(id = "page", label = "", kind = StreamKind.EMBED, url = page)
        }
        val ordered = (direct.distinctBy { it.url } + pages.distinctBy { it.url })
        return ordered.mapIndexed { index, link ->
            link.copy(label = if (link.kind == StreamKind.HLS) "سيرفر ${index + 1}" else "احتياطي")
        }
    }

    /** Extracts the media URL from a player link such as `.../player/hls/?v=542&url=https%3A%2F%2F...m3u8`. */
    fun mediaUrl(playerLink: String): String? {
        val query = playerLink.substringAfter('?', "")
        if (query.isEmpty()) return null
        val raw = query.split('&')
            .firstOrNull { it.startsWith("url=", ignoreCase = true) }
            ?.substringAfter('=')
            ?: return null
        val decoded = runCatching { URLDecoder.decode(raw, "UTF-8") }.getOrNull() ?: return null
        return decoded.takeIf { it.startsWith("http") }
    }

    private const val FOOTBALL = "football"
    const val UNKNOWN_LEAGUE = "مباريات"
}
