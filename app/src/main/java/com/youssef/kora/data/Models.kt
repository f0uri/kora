package com.youssef.kora.data

/** A football match as the app understands it, independent of where it came from. */
data class Match(
    val id: String,
    val league: String,
    val home: String,
    val away: String,
    val homeBadge: String?,
    val awayBadge: String?,
    val startsAtSeconds: Long,
    val endsAtSeconds: Long,
    val isLive: Boolean,
    val viewers: Int,
    val poster: String?,
    val streams: List<StreamLink>,
)

enum class StreamKind { HLS, EMBED }

/** One way to watch a match. [label] is what the player shows; it never names the provider. */
data class StreamLink(
    val id: String,
    val label: String,
    val kind: StreamKind,
    val url: String,
    /** A direct playlist for the same feed, used only if the player page itself fails. */
    val directUrl: String? = null,
)

/** A free, official live channel. Not a fixture: it is a stream that is always on. */
data class Channel(
    val id: String,
    val name: String,
    val logo: String?,
    val url: String,
)
