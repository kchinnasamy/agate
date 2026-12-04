package com.lazydevs.gravel.util

import java.util.Locale

actual fun languageTag(): String = Locale.getDefault().toLanguageTag()
