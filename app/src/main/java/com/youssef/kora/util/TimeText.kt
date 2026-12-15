package com.youssef.kora.util

import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Kick-off times in the words he would use: اليوم، غدًا، اسم النهار، ولا التاريخ. */
object TimeText {

    private val weekdays = arrayOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
    private val months = arrayOf(
        "يناير", "فبراير", "مارس", "أبريل", "ماي", "يونيو",
        "يوليوز", "غشت", "شتنبر", "أكتوبر", "نونبر", "دجنبر",
    )

    fun kickoff(
        epochSeconds: Long,
        nowMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): String {
        if (epochSeconds <= 0L) return ""
        val at = Instant.ofEpochSecond(epochSeconds).atZone(zone)
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val clock = clock(epochSeconds, zone)
        val days = ChronoUnit.DAYS.between(today, at.toLocalDate())
        return when {
            days == 0L -> "اليوم $clock"
            days == 1L -> "غدًا $clock"
            days in 2L..6L -> "${weekdays[at.dayOfWeek.value % 7]} $clock"
            else -> "${at.dayOfMonth} ${months[at.monthValue - 1]} $clock"
        }
    }

    fun clock(epochSeconds: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val at = Instant.ofEpochSecond(epochSeconds).atZone(zone)
        return String.format(Locale.US, "%02d:%02d", at.hour, at.minute)
    }
}
