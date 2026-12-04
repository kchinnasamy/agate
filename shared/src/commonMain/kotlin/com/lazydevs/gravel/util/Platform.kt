package com.lazydevs.gravel.util

/** The phone's language as a BCP 47 tag, e.g. "en-US". */
expect fun languageTag(): String

/** [value] with exactly [places] decimals and a "." separator, whatever the locale. */
fun decimal(value: Double, places: Int): String {
    var factor = 1L
    repeat(places) { factor *= 10 }
    val scaled = kotlin.math.round(kotlin.math.abs(value) * factor).toLong()
    val whole = scaled / factor
    val frac = (scaled % factor).toString().padStart(places, '0')
    val sign = if (value < 0 && scaled != 0L) "-" else ""
    return if (places == 0) "$sign$whole" else "$sign$whole.$frac"
}

/** Percent-encodes [text] for a URL query value (RFC 3986 unreserved characters kept). */
fun urlEncode(text: String): String = buildString {
    for (b in text.encodeToByteArray()) {
        val c = b.toInt() and 0xFF
        val ch = c.toChar()
        if (ch.isLetterOrDigit() && c < 128 || ch == '-' || ch == '.' || ch == '_' || ch == '~') append(ch)
        else append('%').append(c.toString(16).uppercase().padStart(2, '0'))
    }
}
