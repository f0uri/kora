package com.youssef.kora

import com.youssef.kora.data.StreamKind
import com.youssef.kora.data.source.DamiTvParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A trimmed copy of a real response from the match feed, kept verbatim so the parsing rules are
 * tested against the shape the provider actually sends.
 */
private const val SAMPLE = """
{
  "success": true,
  "timestamp": 1797297945,
  "streams": [
    {"category": "basketball", "id": 1, "streams": [
      {"id": "espn-401910104", "name": "Charlotte Hornets vs Toronto Raptors", "status": "live",
       "league": "NBA", "starts_at": 1797292800, "ends_at": 1797303600,
       "teams": {"home": {"name": "Charlotte Hornets", "badge": ""}, "away": {"name": "Toronto Raptors", "badge": ""}},
       "sources": []}
    ]},
    {"category": "football", "id": 2, "streams": [
      {"id": "tsdb-2649028", "name": "América Femenil vs Pumas UNAM Femenil",
       "poster": "https://ondemand.st/img/cards/m/d61bd7ae08d3ead4.jpg", "starts_at": 1797296400,
       "ends_at": 1797307200, "status": "live", "league": "Mexican Liga Femenil", "viewers": 0,
       "teams": {"home": {"name": "América Femenil", "badge": "https://r2.thesportsdb.com/a.png"},
                 "away": {"name": "Pumas UNAM Femenil", "badge": "https://r2.thesportsdb.com/b.png"}},
       "sources": [{"source": "hls", "id": "c1", "name": "TUDN USA", "hd": 1,
         "embed": "https://ondemand.st/player/hls/?v=542&url=https%3A%2F%2Fmessi.damitv.st%2Fc%2Fda07f60d06.m3u8&name=TUDN%20USA"}],
       "embed": "https://ondemand.st/embed/?id=tsdb-2649028"},
      {"id": "mm-own-c8229968db", "name": "Adelaide United FC vs Brisbane Roar FC",
       "starts_at": 1797323400, "ends_at": 1797334200, "status": "upcoming", "league": "A-League",
       "teams": {"home": {"name": "Adelaide United FC", "badge": ""}, "away": {"name": "Brisbane Roar FC", "badge": ""}},
       "sources": [{"source": "hls", "id": "c1", "name": "TNT Sports 1 UK",
         "embed": "https://ondemand.st/player/hls/?v=542&url=https%3A%2F%2Fmessi.damitv.st%2Fc%2F8afdcdd622.m3u8&name=TNT"}],
       "embed": "https://ondemand.st/embed/?id=mm-own-c8229968db"}
    ]}
  ]
}
"""

class DamiTvParserTest {

    @Test
    fun `keeps football only and reads the match fields`() {
        val matches = DamiTvParser.parse(SAMPLE)
        assertEquals(2, matches.size)
        assertTrue(matches.none { it.league == "NBA" })

        val live = matches.first { it.id == "tsdb-2649028" }
        assertEquals("América Femenil", live.home)
        assertEquals("Pumas UNAM Femenil", live.away)
        assertEquals("Mexican Liga Femenil", live.league)
        assertTrue(live.isLive)
        assertEquals(1797296400L, live.startsAtSeconds)
        assertNotNull(live.homeBadge)
    }

    @Test
    fun `sorts by kick-off`() {
        val matches = DamiTvParser.parse(SAMPLE)
        assertEquals(listOf("tsdb-2649028", "mm-own-c8229968db"), matches.map { it.id })
    }

    @Test
    fun `pulls the media url out of a player link`() {
        val url = DamiTvParser.mediaUrl(
            "https://ondemand.st/player/hls/?v=542&url=https%3A%2F%2Fmessi.damitv.st%2Fc%2F8afdcdd622.m3u8&name=TNT",
        )
        assertEquals("https://messi.damitv.st/c/8afdcdd622.m3u8", url)
    }

    @Test
    fun `returns null when a link carries no media url`() {
        assertNull(DamiTvParser.mediaUrl("https://ondemand.st/embed/?id=tsdb-2649028"))
        assertNull(DamiTvParser.mediaUrl(""))
    }

    @Test
    fun `builds playable feeds and never names the provider`() {
        val match = DamiTvParser.parse(SAMPLE).first { it.id == "tsdb-2649028" }
        // The direct media URL first, then the provider's own player page as the last resort.
        assertEquals(2, match.streams.size)
        val direct = match.streams.first()
        assertEquals(StreamKind.HLS, direct.kind)
        assertEquals("https://messi.damitv.st/c/da07f60d06.m3u8", direct.url)
        assertEquals("سيرفر 1", direct.label)
        assertEquals(StreamKind.EMBED, match.streams.last().kind)
        assertEquals("احتياطي", match.streams.last().label)
        assertTrue(match.streams.none { it.label.contains("DAMITV", ignoreCase = true) })
    }

    @Test
    fun `falls back to the player page when no media url exists`() {
        val raw = """
        {"success": true, "streams": [{"category": "football", "streams": [
          {"id": "x1", "name": "A vs B", "status": "upcoming", "league": "Test", "starts_at": 10,
           "teams": {"home": {"name": "A"}, "away": {"name": "B"}},
           "sources": [{"id": "s1", "embed": "https://example.test/embed/?id=x1"}]}
        ]}]}
        """
        val match = DamiTvParser.parse(raw).single()
        assertEquals(StreamKind.EMBED, match.streams.single().kind)
        assertEquals("https://example.test/embed/?id=x1", match.streams.single().url)
    }

    @Test
    fun `splits team names out of the title when teams are missing`() {
        val raw = """
        {"success": true, "streams": [{"category": "football", "streams": [
          {"id": "y1", "name": "Raja vs Wydad", "status": "upcoming", "league": "Botola", "starts_at": 5, "sources": []}
        ]}]}
        """
        val match = DamiTvParser.parse(raw).single()
        assertEquals("Raja", match.home)
        assertEquals("Wydad", match.away)
    }

    @Test
    fun `an unsuccessful envelope yields nothing`() {
        assertTrue(DamiTvParser.parse("""{"success": false, "streams": []}""").isEmpty())
    }
}
