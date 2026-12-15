package com.youssef.kora.ui.home

import com.youssef.kora.data.LeagueCatalog
import com.youssef.kora.data.LeagueFilter
import com.youssef.kora.data.Match
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** A row in the match list: a day, a country-and-competition separator, or a match. */
sealed interface MatchItem {
    data class Day(val label: String) : MatchItem
    data class Group(
        val day: String,
        val country: String,
        val league: String,
        val count: Int,
        val live: Boolean,
    ) : MatchItem
    data class Row(val match: Match) : MatchItem
}

/** The list key for an item. A competition that spans several days appears once per day, so the
 * day is part of the key: without it the lazy list receives the same key twice and throws. */
fun MatchItem.listKey(): String = when (this) {
    is MatchItem.Day -> "day-$label"
    is MatchItem.Group -> "group-$day-$country-$league"
    is MatchItem.Row -> "match-${match.id}"
}

object MatchSections {

    /**
     * The shape FotMob uses, in our own words: live first under its own heading, then day by day,
     * and inside a day grouped by country and then competition. The order the feed gave inside a
     * competition is kept exactly as it came.
     */
    fun build(
        matches: List<Match>,
        filter: LeagueFilter = LeagueFilter.all,
        nowMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<MatchItem> {
        val kept = matches.filter { filter.keeps(LeagueCatalog.of(it.league).key) }
        if (kept.isEmpty()) return emptyList()

        val items = mutableListOf<MatchItem>()
        val live = kept.filter { it.isLive }
        if (live.isNotEmpty()) {
            items += MatchItem.Day(LIVE_LABEL)
            items += groups(live, LIVE_LABEL)
        }

        val upcoming = kept.filterNot { it.isLive }
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        upcoming
            .groupBy { Instant.ofEpochSecond(it.startsAtSeconds).atZone(zone).toLocalDate() }
            .toSortedMap()
            .forEach { (date, dayMatches) ->
                items += MatchItem.Day(dayLabel(today, date))
                items += groups(dayMatches, dayLabel(today, date))
            }
        return items
    }

    private fun groups(matches: List<Match>, day: String): List<MatchItem> {
        val byLeague = matches.groupBy { LeagueCatalog.of(it.league).key }
        val ordered = byLeague.entries.sortedWith(
            compareBy(
                { entry -> LeagueCatalog.of(entry.value.first().league).priority },
                { entry -> LeagueCatalog.of(entry.value.first().league).name },
            ),
        )
        val out = mutableListOf<MatchItem>()
        for ((_, leagueMatches) in ordered) {
            val info = LeagueCatalog.of(leagueMatches.first().league)
            out += MatchItem.Group(
                day = day,
                country = info.country,
                league = info.name,
                count = leagueMatches.size,
                live = leagueMatches.any { it.isLive },
            )
            out += leagueMatches.map { MatchItem.Row(it) }
        }
        return out
    }

    fun dayLabel(today: java.time.LocalDate, date: java.time.LocalDate): String {
        val days = ChronoUnit.DAYS.between(today, date)
        return when {
            days == 0L -> "اليوم"
            days == 1L -> "غدًا"
            else -> TimeLabels.weekdayAndDate(date)
        }
    }

    fun nextMatch(matches: List<Match>, nowSeconds: Long): Match? =
        matches.filter { it.startsAtSeconds > nowSeconds }.minByOrNull { it.startsAtSeconds }

    fun liveCount(matches: List<Match>): Int = matches.count { it.isLive }

    private const val LIVE_LABEL = "مباشر الآن"
}
