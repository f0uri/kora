package com.youssef.kora.ui.home

import java.time.LocalDate

/** Arabic day and month names, the ones he would say. */
object TimeLabels {
    private val weekdays = arrayOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
    private val months = arrayOf(
        "يناير", "فبراير", "مارس", "أبريل", "ماي", "يونيو",
        "يوليوز", "غشت", "شتنبر", "أكتوبر", "نونبر", "دجنبر",
    )

    fun weekdayAndDate(date: LocalDate): String =
        "${weekdays[date.dayOfWeek.value % 7]} ${date.dayOfMonth} ${months[date.monthValue - 1]}"
}
