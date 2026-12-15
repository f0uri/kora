package com.youssef.kora.ui.home

import com.youssef.kora.data.Match

/** A row in the match list: either a competition heading or a match under it. */
sealed interface MatchItem {
    data class Section(val league: String, val count: Int, val live: Boolean) : MatchItem
    data class Row(val match: Match) : MatchItem
}

object MatchSections {

    /**
     * Groups by competition, live competitions first, then by the earliest kick-off in each.
     * Inside a competition the live match comes first, then the rest in kick-off order.
     */
    fun build(matches: List<Match>): List<MatchItem> {
        if (matches.isEmpty()) return emptyList()
        val groups = matches.groupBy { it.league }
        val ordered = groups.entries.sortedWith(
            compareBy(
                { entry -> if (entry.value.any { match -> match.isLive }) 0 else 1 },
                { entry -> entry.value.minOf { match -> match.startsAtSeconds } },
            ),
        )
        return ordered.flatMap { (league, items) ->
            val sorted = items.sortedWith(
                compareBy({ match -> if (match.isLive) 0 else 1 }, { match -> match.startsAtSeconds }),
            )
            listOf(MatchItem.Section(league, sorted.size, sorted.any { it.isLive })) +
                sorted.map { MatchItem.Row(it) }
        }
    }

    /** The next match that has not started, for the honest empty state. */
    fun nextMatch(matches: List<Match>, nowSeconds: Long): Match? =
        matches.filter { it.startsAtSeconds > nowSeconds }.minByOrNull { it.startsAtSeconds }

    fun liveCount(matches: List<Match>): Int = matches.count { it.isLive }
}
