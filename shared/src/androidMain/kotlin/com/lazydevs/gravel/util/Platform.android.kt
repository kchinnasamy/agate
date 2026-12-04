package com.lazydevs.gravel.util

import java.util.Locale

actual fun languageTag(): String = Locale.getDefault().toLanguageTag()

actual fun localizedDecimal(value: Double, places: Int): String = String.format(Locale.getDefault(), "%.${places}f", value)
