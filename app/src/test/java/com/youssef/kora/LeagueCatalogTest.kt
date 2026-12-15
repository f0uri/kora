package com.youssef.kora

import com.youssef.kora.data.LeagueCatalog
import com.youssef.kora.data.LeagueFilter
import com.youssef.kora.ui.home.initials
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LeagueCatalogTest {

    @Test
    fun `the competitions he named read the way he names them`() {
        assertEquals("إنجلترا", LeagueCatalog.of("EPL").country)
        assertEquals("الدوري الإنجليزي الممتاز", LeagueCatalog.of("EPL").name)
        assertEquals("إسبانيا", LeagueCatalog.of("LaLiga").country)
        assertEquals("المغرب", LeagueCatalog.of("Botola").country)
        assertEquals("البطولة المغربية", LeagueCatalog.of("Botola").name)
        assertEquals("أوروبا", LeagueCatalog.of("UCL").country)
    }

    @Test
    fun `the feed's spelling variations still land on the same competition`() {
        assertEquals(LeagueCatalog.of("EPL").key, LeagueCatalog.of("epl").key)
        assertEquals(LeagueCatalog.of("Botola").key, LeagueCatalog.of("Botola Pro").key)
    }

    @Test
    fun `an unknown competition keeps the feed's label and sorts last`() {
        val info = LeagueCatalog.of("Some New Cup")
        assertEquals("Some New Cup", info.name)
        assertEquals(LeagueCatalog.UNKNOWN_COUNTRY, info.country)
        assertTrue(info.priority > LeagueCatalog.of("Botola").priority)
    }

    @Test
    fun `the english chip covers the english divisions`() {
        val england = LeagueFilter.byId("epl")
        assertTrue(england.keeps(LeagueCatalog.of("EPL").key))
        assertTrue(england.keeps(LeagueCatalog.of("Championship").key))
        assertTrue(!england.keeps(LeagueCatalog.of("LaLiga").key))
    }

    @Test
    fun `initials for the badge fallback`() {
        assertEquals("مس", initials("مانشستر سيتي").replace(" ", ""))
        assertEquals("HC", initials("Hull City"))
        assertEquals("?", initials("  "))
    }
}
