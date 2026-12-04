package com.lazydevs.gravel.util

import platform.Foundation.NSLocale
import platform.Foundation.NSNumber
import platform.Foundation.NSNumberFormatter
import platform.Foundation.NSNumberFormatterDecimalStyle
import platform.Foundation.currentLocale
import platform.Foundation.localeIdentifier

actual fun languageTag(): String = NSLocale.currentLocale.localeIdentifier.replace('_', '-')

actual fun localizedDecimal(value: Double, places: Int): String {
    val f = NSNumberFormatter()
    f.numberStyle = NSNumberFormatterDecimalStyle
    f.minimumFractionDigits = places.toULong()
    f.maximumFractionDigits = places.toULong()
    return f.stringFromNumber(NSNumber(double = value)) ?: decimal(value, places)
}
