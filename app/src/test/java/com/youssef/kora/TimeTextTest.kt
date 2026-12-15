package com.youssef.kora

import com.youssef.kora.util.TimeText
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class TimeTextTest {

    private val zone: ZoneId = ZoneId.of("Africa/Casablanca")
    private val nowMillis: Long = LocalDateTime.of(2026, 12, 15, 12, 0)
        .atZone(zone)
        .toInstant()
        .toEpochMilli()

    private fun secondsOf(day: Int, hour: Int, minute: Int): Long =
        LocalDateTime.of(2026, 12, day, hour, minute).atZone(zone).toInstant().toEpochMilli() / 1000L

    @Test
    fun `today`() {
        assertEquals("اليوم 21:00", TimeText.kickoff(secondsOf(15, 21, 0), nowMillis, zone))
    }

    @Test
    fun `tomorrow`() {
        assertEquals("غدًا 19:45", TimeText.kickoff(secondsOf(16, 19, 45), nowMillis, zone))
    }

    @Test
    fun `within the week uses the weekday name`() {
        // 19 December 2026 is a Saturday.
        assertEquals("السبت 20:00", TimeText.kickoff(secondsOf(19, 20, 0), nowMillis, zone))
    }

    @Test
    fun `further out uses the date`() {
        val kickoff = LocalDateTime.of(2027, 1, 3, 18, 30).atZone(zone).toInstant().toEpochMilli() / 1000L
        assertEquals("3 يناير 18:30", TimeText.kickoff(kickoff, nowMillis, zone))
    }

    @Test
    fun `a missing time prints nothing`() {
        assertEquals("", TimeText.kickoff(0L, nowMillis, zone))
    }
}
