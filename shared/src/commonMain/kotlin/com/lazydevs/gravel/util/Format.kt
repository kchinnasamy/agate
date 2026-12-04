package com.lazydevs.gravel.util

import kotlinx.datetime.LocalDate

/** Date layouts the UI uses; each platform renders them in the phone's language and order. */
enum class DateLayout { WeekdayDayMonth, DayMonth, MonthYear }

/** Short clock time, e.g. "4:15 PM" or "16:15". */
expect fun formatTime(epochMillis: Long): String

/** Medium date and short time, e.g. "Dec 3, 2026, 4:15 PM". */
expect fun formatDateTime(epochMillis: Long): String

/** A whole number with the locale's grouping, e.g. "12,345". */
expect fun formatGrouped(value: Long): String

expect fun formatDate(date: LocalDate, layout: DateLayout): String

/** One-letter weekday name, e.g. "M". */
expect fun narrowWeekday(date: LocalDate): String
