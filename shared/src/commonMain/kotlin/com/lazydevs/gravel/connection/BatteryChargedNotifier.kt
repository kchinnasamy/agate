package com.lazydevs.gravel.connection

/**
 * Says "fully charged" once per charge. Quiet for a watch that was already full when it connected,
 * and latched until the level has dropped a little, so topping up does not nag on every blip.
 */
class BatteryChargedNotifier(private val notify: (watchName: String) -> Unit) {
    private val lastLevels = mutableMapOf<String, Int?>()
    private val notified = mutableSetOf<String>()

    fun onBatteryLevel(id: String, watchName: String, level: Int?) {
        val previous = lastLevels.put(id, level)
        if (level == null) return
        if (level <= RENOTIFY_LEVEL) notified.remove(id)
        if (previous == null || previous >= FULL_LEVEL || level < FULL_LEVEL) return
        if (!notified.add(id)) return
        notify(watchName)
    }

    fun forget(id: String) {
        lastLevels.remove(id)
    }

    private companion object {
        const val FULL_LEVEL = 100
        const val RENOTIFY_LEVEL = 97
    }
}
