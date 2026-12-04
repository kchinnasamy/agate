package com.lazydevs.gravel.ui.notificationapps

import com.lazydevs.gravel.notifications.AppChannels
import com.lazydevs.gravel.notifications.AppMute
import com.lazydevs.gravel.notifications.Decision
import com.lazydevs.gravel.notifications.RecentNotification
import com.lazydevs.gravel.testing.FakeNotificationSettings
import com.lazydevs.gravel.testing.MainDispatcherRule
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppDetailMuteAndLookTest {
    @get:Rule val main = MainDispatcherRule()

    @Test
    fun `timed mutes go through muteAppUntil, the rest set a state`() = runTest(main.dispatcher) {
        val settings = FakeNotificationSettings()
        val vm = AppDetailViewModel("com.example.chat", settings)
        vm.state.launchIn(backgroundScope)
        val now = 1_700_000_000_000L
        vm.setMute(MuteChoice.OneHour, now)
        vm.setMute(MuteChoice.Weekends, now)
        vm.setMute(MuteChoice.Off, now)
        assertEquals(listOf("muteuntil:com.example.chat:${now + 3_600_000}", "mute:com.example.chat:Weekends", "mute:com.example.chat:Normal"), settings.calls)
    }

    @Test
    fun `until tomorrow is the next local midnight`() {
        val zone = ZoneId.of("Europe/Paris")
        val noon = java.time.ZonedDateTime.of(2026, 12, 3, 12, 0, 0, 0, zone).toInstant().toEpochMilli()
        val midnight = java.time.ZonedDateTime.of(2026, 12, 4, 0, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(midnight, nextLocalMidnight(noon, kotlinx.datetime.TimeZone.of("Europe/Paris")))
    }

    @Test
    fun `look changes keep the other two fields, and recent notifications are listed`() = runTest(main.dispatcher) {
        val settings = FakeNotificationSettings()
        settings.channelsByPackage.value = mapOf(
            "com.example.chat" to AppChannels("com.example.chat", "Chat", enabled = true, allowDuplicates = false, sendImages = true, groups = emptyList(), vibePattern = "Pulses", icon = "system://images/GENERIC_EMAIL"),
        )
        settings.recentFlow.value = mapOf("com.example.chat" to listOf(RecentNotification(1L, "Hi", "there", Decision.Sent)))
        val vm = AppDetailViewModel("com.example.chat", settings)
        vm.state.launchIn(backgroundScope)
        assertEquals("Pulses", vm.state.value.vibePattern)
        assertEquals(1, vm.state.value.recent.size)
        assertTrue(vm.state.value.icons.isNotEmpty())
        vm.setColor("Red")
        assertEquals(listOf("look:com.example.chat:Pulses:Red:system://images/GENERIC_EMAIL"), settings.calls)
        assertEquals(AppMute.Normal, vm.state.value.mute)
    }
}
