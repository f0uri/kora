package com.youssef.kora.ui

import com.youssef.kora.data.StreamLink

/** What the player needs, whether it is a match or a channel. */
data class PlayRequest(
    val title: String,
    val subtitle: String,
    val streams: List<StreamLink>,
    val homeBadge: String? = null,
    val awayBadge: String? = null,
)
