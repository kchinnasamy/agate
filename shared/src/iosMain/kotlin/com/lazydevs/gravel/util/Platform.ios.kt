package com.lazydevs.gravel.util

import platform.Foundation.NSLocale
import platform.Foundation.currentLocale
import platform.Foundation.localeIdentifier

actual fun languageTag(): String = NSLocale.currentLocale.localeIdentifier.replace('_', '-')
