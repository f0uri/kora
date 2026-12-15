package com.youssef.kora

import com.youssef.kora.data.Match
import com.youssef.kora.ui.home.MatchItem
import com.youssef.kora.ui.home.MatchSections
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private fun match(
    id: String,
    league: String,
    startsAt: Long,
    live: Boolean = false,
) = Match(
    id = id,
    league = league,
    home = "Home $id",
    away = "Away $id",
    homeBadge = null,
    awayBadge = null,
    startsAtSeconds = startsAt,
    endsAtSeconds = startsAt + 7200,
    isLive = live,
    viewers = 0,
    poster = null,
    streams = emptyList(),
)

class MatchSectionsTest {

    @Test
    fun `groups by competition, live competitions first`() {
        val items = MatchSections.build(
            listOf(
                match("a", "League Two", 500),
                match("b", "League One", 100, live = true),
                match("c", "League Two", 200),
            ),
        )
        val sections = items.filterIsInstance<MatchItem.Section>()
        assertEquals(listOf("League One", "League Two"), sections.map { it.league })
        assertTrue(sections.first().live)
        assertEquals(2, sections.last().count)
    }

    @Test
    fun `inside a competition the live match comes first`() {
        val items = MatchSections.build(
            listOf(
                match("early", "Botola", 100),
                match("live", "Botola", 900, live = true),
            ),
        )
        val rows = items.filterIsInstance<MatchItem.Row>()
        assertEquals(listOf("live", "early"), rows.map { it.match.id })
    }

    @Test
    fun `the next match is the soonest one that has not started`() {
        val matches = listOf(match("past", "A", 100), match("next", "B", 500), match("later", "C", 900))
        assertEquals("next", MatchSections.nextMatch(matches, 400)?.id)
    }

    @Test
    fun `no matches means no rows`() {
        assertTrue(MatchSections.build(emptyList()).isEmpty())
    }
}
