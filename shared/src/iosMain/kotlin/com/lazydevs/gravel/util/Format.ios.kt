package com.lazydevs.gravel.util

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterMediumStyle
import platform.Foundation.NSDateFormatterNoStyle
import platform.Foundation.NSDateFormatterShortStyle
import platform.Foundation.NSNumber
import platform.Foundation.NSNumberFormatter
import platform.Foundation.NSNumberFormatterDecimalStyle
import platform.Foundation.dateWithTimeIntervalSince1970

private fun nsDate(epochMillis: Long) = NSDate.dateWithTimeIntervalSince1970(epochMillis / 1000.0)

actual fun formatTime(epochMillis: Long): String = NSDateFormatter().apply {
    dateStyle = NSDateFormatterNoStyle
    timeStyle = NSDateFormatterShortStyle
}.stringFromDate(nsDate(epochMillis))

actual fun formatDateTime(epochMillis: Long): String = NSDateFormatter().apply {
    dateStyle = NSDateFormatterMediumStyle
    timeStyle = NSDateFormatterShortStyle
}.stringFromDate(nsDate(epochMillis))

actual fun formatGrouped(value: Long): String = NSNumberFormatter().apply {
    numberStyle = NSNumberFormatterDecimalStyle
}.stringFromNumber(NSNumber(longLong = value)) ?: value.toString()

actual fun formatDate(date: LocalDate, layout: DateLayout): String {
    val template = when (layout) {
        DateLayout.WeekdayDayMonth -> "EEEdMMM"
        DateLayout.DayMonth -> "dMMM"
        DateLayout.MonthYear -> "MMMMyyyy"
    }
    val f = NSDateFormatter()
    f.setLocalizedDateFormatFromTemplate(template)
    return f.stringFromDate(nsDate(date.atStartOfDayIn(TimeZone.currentSystemDefault()).toEpochMilliseconds()))
}

actual fun narrowWeekday(date: LocalDate): String {
    val f = NSDateFormatter()
    f.setLocalizedDateFormatFromTemplate("EEEEE")
    return f.stringFromDate(nsDate(date.atStartOfDayIn(TimeZone.currentSystemDefault()).toEpochMilliseconds()))
}
