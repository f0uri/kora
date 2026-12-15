package com.youssef.kora

import com.youssef.kora.data.source.M3uParser
import com.youssef.kora.data.source.OfficialChannelsSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val PLAYLIST = """
#EXTM3U
#EXTINF:-1 tvg-id="FIFAPlus.uk@English" tvg-logo="https://img.test/fifa.png" group-title="Sports",FIFA+ (1080p)
https://stream.test/fifa.m3u8
#EXTINF:-1 tvg-id="RedBullTV.at@EUMENA" tvg-logo="https://img.test/rb.png" group-title="Outdoor;Sports",Red Bull TV (1080p)
https://stream.test/rb.m3u8
#EXTINF:-1 tvg-id="OlympicChannel.es@SD" group-title="Sports",Olympic Channel (1080p) [Geo-blocked]
https://stream.test/olympic.m3u8
#EXTINF:-1 tvg-id="SomeSport.us@SD" group-title="Sports",Some Sports Channel (720p)
https://stream.test/other.m3u8
#EXTINF:-1 tvg-id="FIFAPlus.uk@English" tvg-logo="https://img.test/fifa.png" group-title="Sports",FIFA+ (1080p)
https://stream.test/fifa.m3u8
"""

class M3uParserTest {

    @Test
    fun `reads name, logo, group and url`() {
        val entries = M3uParser.parse(PLAYLIST)
        assertEquals(5, entries.size)
        val first = entries.first()
        assertEquals("FIFA+ (1080p)", first.name)
        assertEquals("https://img.test/fifa.png", first.logo)
        assertEquals("Sports", first.group)
        assertEquals("https://stream.test/fifa.m3u8", first.url)
    }

    @Test
    fun `an entry without a logo has none`() {
        val olympic = M3uParser.parse(PLAYLIST).first { it.name.startsWith("Olympic") }
        assertNull(olympic.logo)
    }

    @Test
    fun `keeps only official free platforms, cleaned and de-duplicated`() {
        val channels = OfficialChannelsSource().channelsFrom(PLAYLIST)
        assertEquals(listOf("FIFA+", "Red Bull TV", "Olympic Channel"), channels.map { it.name })
        assertEquals(3, channels.map { it.url }.distinct().size)
    }

    @Test
    fun `drops entries with no stream url`() {
        val channels = OfficialChannelsSource().channelsFrom("#EXTM3U\n#EXTINF:-1,FIFA+ (720p)\n")
        assertTrue(channels.isEmpty())
    }
}
