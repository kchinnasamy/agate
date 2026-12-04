package com.lazydevs.gravel.util

/** The phone's language as a BCP 47 tag, e.g. "en-US". */
expect fun languageTag(): String

/** [value] with [places] decimals in the phone's number format, e.g. "1,5" in German. */
expect fun localizedDecimal(value: Double, places: Int): String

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

/** Form-encodes [text] for a URL query value, like java.net.URLEncoder: space becomes "+". */
fun urlEncode(text: String): String = buildString {
    for (b in text.encodeToByteArray()) {
        val c = b.toInt() and 0xFF
        val ch = c.toChar()
        if (ch.isLetterOrDigit() && c < 128 || ch == '-' || ch == '.' || ch == '_' || ch == '*') append(ch)
        else if (ch == ' ') append('+')
        else append('%').append(c.toString(16).uppercase().padStart(2, '0'))
    }
}

/** Decodes a percent-encoded URL query value; "+" means a space. Invalid escapes are kept as they are. */
fun urlDecode(text: String): String {
    val out = ArrayList<Byte>(text.length)
    var i = 0
    while (i < text.length) {
        val c = text[i]
        when {
            c == '+' -> { out.add(' '.code.toByte()); i++ }
            c == '%' && i + 2 < text.length + 0 && i + 2 <= text.length - 1 + 0 ->
                text.substring(i + 1, i + 3).toIntOrNull(16)?.let { out.add(it.toByte()); i += 3 } ?: run { out.add(c.code.toByte()); i++ }
            else -> { c.toString().encodeToByteArray().forEach(out::add); i++ }
        }
    }
    return out.toByteArray().decodeToString()
}
