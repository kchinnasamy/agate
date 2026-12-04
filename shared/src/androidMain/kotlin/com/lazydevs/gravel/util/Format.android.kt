package com.lazydevs.gravel.util

import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate
import java.text.DateFormat
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Date
import java.util.Locale

actual fun formatTime(epochMillis: Long): String = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(epochMillis))

actual fun formatDateTime(epochMillis: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(epochMillis))

actual fun formatGrouped(value: Long): String = String.format(Locale.getDefault(), "%,d", value)

actual fun formatDate(date: LocalDate, layout: DateLayout): String {
    val pattern = when (layout) {
        DateLayout.WeekdayDayMonth -> "EEE, d MMM"
        DateLayout.DayMonth -> "d MMM"
        DateLayout.MonthYear -> "MMMM yyyy"
    }
    return date.toJavaLocalDate().format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
}

actual fun narrowWeekday(date: LocalDate): String =
    date.toJavaLocalDate().dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())
