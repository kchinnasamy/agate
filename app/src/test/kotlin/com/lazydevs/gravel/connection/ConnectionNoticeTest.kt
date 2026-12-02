package com.lazydevs.gravel.connection

import com.lazydevs.gravel.core.WatchLink
import com.lazydevs.gravel.core.WatchSummary
import org.junit.Test
import kotlin.test.assertEquals

class ConnectionNoticeTest {
    private val connected = WatchSummary("a", "Pebble 7DA1", paired = true, link = WatchLink.Connected)
    private val nearby = WatchSummary("b", "Pebble 1234", paired = false, link = WatchLink.Connected)

    @Test
    fun `connected paired watch is reported by name`() {
        assertEquals(ConnectionNotice.Connected("Pebble 7DA1"), connectionNotificationText(listOf(connected), false, false))
    }

    @Test
    fun `no paired connected watch means disconnected, even if something nearby is linked`() {
        assertEquals(ConnectionNotice.Disconnected, connectionNotificationText(emptyList(), false, false))
        assertEquals(ConnectionNotice.Disconnected, connectionNotificationText(listOf(nearby), false, false))
        assertEquals(ConnectionNotice.Disconnected, connectionNotificationText(listOf(connected.copy(link = WatchLink.Connecting)), false, false))
    }

    @Test
    fun `dictation nag only when it was wanted and is not running`() {
        assertEquals(ConnectionNotice.DictationOff("Pebble 7DA1"), connectionNotificationText(listOf(connected), true, false))
        assertEquals(ConnectionNotice.Connected("Pebble 7DA1"), connectionNotificationText(listOf(connected), true, true))
        assertEquals(ConnectionNotice.Connected("Pebble 7DA1"), connectionNotificationText(listOf(connected), false, false))
    }
}
