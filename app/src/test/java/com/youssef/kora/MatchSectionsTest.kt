package com.youssef.kora

import com.youssef.kora.data.LeagueCatalog
import com.youssef.kora.data.LeagueFilter
import com.youssef.kora.data.Match
import com.youssef.kora.ui.home.MatchItem
import com.youssef.kora.ui.home.MatchSections
import com.youssef.kora.ui.home.listKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

private val zone: ZoneId = ZoneId.of("Africa/Casablanca")

private fun match(
    id: String,
    league: String,
    day: Int,
    hour: Int,
    live: Boolean = false,
) = Match(
    id = id,
    league = league,
    home = "Home $id",
    away = "Away $id",
    homeBadge = null,
    awayBadge = null,
    startsAtSeconds = LocalDateTime.of(2026, 12, day, hour, 0).atZone(zone).toInstant().toEpochMilli() / 1000L,
    endsAtSeconds = LocalDateTime.of(2026, 12, day, hour, 0).plusHours(2).atZone(zone).toInstant().toEpochMilli() / 1000L,
    isLive = live,
    viewers = 0,
    poster = null,
    streams = emptyList(),
)

class MatchSectionsTest {

    private val now = LocalDateTime.of(2026, 12, 15, 12, 0).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `live comes first, then the day, then country and competition`() {
        val items = MatchSections.build(
            listOf(
                match("a", "EPL", 15, 20),
                match("b", "LaLiga", 15, 21),
                match("c", "EPL", 15, 22, live = true),
            ),
            LeagueFilter.all,
            now,
            zone,
        )
        val days = items.filterIsInstance<MatchItem.Day>().map { it.label }
        assertEquals(listOf("مباشر الآن", "اليوم"), days)
        val groups = items.filterIsInstance<MatchItem.Group>()
        assertEquals(listOf("إنجلترا", "إنجلترا", "إسبانيا"), groups.map { it.country })
        assertTrue(groups.first().live)
    }

    @Test
    fun `the feed order inside a competition is kept`() {
        val items = MatchSections.build(
            listOf(match("second", "EPL", 15, 22), match("first", "EPL", 15, 20)),
            LeagueFilter.all,
            now,
            zone,
        )
        assertEquals(
            listOf("second", "first"),
            items.filterIsInstance<MatchItem.Row>().map { it.match.id },
        )
    }

    @Test
    fun `a filter keeps only its competitions`() {
        val all = listOf(match("e", "EPL", 15, 20), match("s", "LaLiga", 15, 21), match("m", "Botola", 16, 19))
        val spain = MatchSections.build(all, LeagueFilter.byId("spain"), now, zone)
        assertEquals(listOf("s"), spain.filterIsInstance<MatchItem.Row>().map { it.match.id })
        val botola = MatchSections.build(all, LeagueFilter.byId("botola"), now, zone)
        assertEquals(listOf("m"), botola.filterIsInstance<MatchItem.Row>().map { it.match.id })
        assertEquals("غدًا", botola.filterIsInstance<MatchItem.Day>().single().label)
    }

    @Test
    fun `a competition the catalogue does not know still appears`() {
        val items = MatchSections.build(listOf(match("x", "Some New Cup", 15, 18)), LeagueFilter.all, now, zone)
        val group = items.filterIsInstance<MatchItem.Group>().single()
        assertEquals(LeagueCatalog.UNKNOWN_COUNTRY, group.country)
        assertEquals("Some New Cup", group.league)
    }

    @Test
    fun `an empty filter result is empty, not a wrong list`() {
        assertTrue(MatchSections.build(listOf(match("e", "EPL", 15, 20)), LeagueFilter.byId("botola"), now, zone).isEmpty())
    }

    @Test
    fun `list keys are unique even when a competition spans several days`() {
        val items = MatchSections.build(
            listOf(
                match("e1", "EPL", 15, 20),
                match("e2", "EPL", 16, 20),
                match("e3", "EPL", 17, 20),
                match("s1", "LaLiga", 15, 21),
                match("s2", "LaLiga", 16, 21),
            ),
            LeagueFilter.all,
            now,
            zone,
        )
        val keys = items.map { it.listKey() }
        assertEquals(keys.size, keys.distinct().size)
    }

    @Test
    fun `day labels`() {
        val today = LocalDate.of(2026, 12, 15)
        assertEquals("اليوم", MatchSections.dayLabel(today, today))
        assertEquals("غدًا", MatchSections.dayLabel(today, today.plusDays(1)))
        assertEquals("السبت 19 دجنبر", MatchSections.dayLabel(today, today.plusDays(4)))
    }
}
