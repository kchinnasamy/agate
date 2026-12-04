package com.lazydevs.gravel.apps

/** Dotted version comparison ("1.2.10" is newer than "1.2.9"); non-numeric parts compare as text. */
object AppVersions {
    fun isNewer(candidate: String?, current: String?): Boolean {
        if (candidate.isNullOrBlank() || current.isNullOrBlank()) return false
        val a = parts(candidate)
        val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrNull(i) ?: "0"
            val y = b.getOrNull(i) ?: "0"
            val xi = x.toIntOrNull()
            val yi = y.toIntOrNull()
            val cmp = if (xi != null && yi != null) xi.compareTo(yi) else x.compareTo(y)
            if (cmp != 0) return cmp > 0
        }
        return false
    }

    private fun parts(v: String) = v.trim().removePrefix("v").split('.', '-', '_').filter { it.isNotEmpty() }
}
