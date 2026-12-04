package com.lazydevs.gravel.connection

import org.junit.Test
import kotlin.test.assertEquals

class BatteryChargedNotifierTest {
    @Test
    fun `notifies once when a watch reaches full, not when it connects already full`() {
        val fired = mutableListOf<String>()
        val n = BatteryChargedNotifier { fired += it }
        n.onBatteryLevel("a", "Pebble", 100)   // first reading: already full, stay quiet
        n.onBatteryLevel("a", "Pebble", 99)
        n.onBatteryLevel("a", "Pebble", 100)   // reached full
        n.onBatteryLevel("a", "Pebble", 99)
        n.onBatteryLevel("a", "Pebble", 100)   // blip back to 100: latched
        assertEquals(listOf("Pebble"), fired)
        n.onBatteryLevel("a", "Pebble", 96)
        n.onBatteryLevel("a", "Pebble", 100)   // dropped below the latch, so this is a new charge
        assertEquals(listOf("Pebble", "Pebble"), fired)
    }
}
