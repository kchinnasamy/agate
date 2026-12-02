package com.lazydevs.gravel.ui.notificationapps

import com.lazydevs.gravel.notifications.AppChannels
import com.lazydevs.gravel.notifications.AppRow
import com.lazydevs.gravel.notifications.ChannelGroupRow
import com.lazydevs.gravel.notifications.ChannelRow
import com.lazydevs.gravel.notifications.NotificationPrefs
import com.lazydevs.gravel.testing.FakeNotificationSettings
import com.lazydevs.gravel.testing.MainDispatcherRule
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NotificationAppsViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val settings = FakeNotificationSettings()

    private val chat = AppRow("com.example.chat", "Chat", enabled = true, notificationCount = 3)
    private val mail = AppRow("com.example.mail", "Mail", enabled = false, notificationCount = 0)

    @Test
    fun `list state and search filter`() = runTest(main.dispatcher) {
        val vm = NotificationAppsViewModel(settings)
        vm.state.launchIn(backgroundScope)
        settings.appsFlow.value = listOf(chat, mail)
        settings.prefsFlow.value = NotificationPrefs(sendNotifications = false, respectDoNotDisturb = true)

        assertFalse(vm.state.value.loading)
        assertFalse(vm.state.value.sendNotifications)
        assertTrue(vm.state.value.respectDoNotDisturb)
        assertEquals(listOf(chat, mail), vm.state.value.filteredApps)

        vm.setQuery("  MA ")
        assertEquals(listOf(mail), vm.state.value.filteredApps, "case-insensitive, trimmed")
        vm.setQuery("")
        assertEquals(2, vm.state.value.filteredApps.size)
    }

    @Test
    fun `toggles are forwarded to the settings`() {
        val vm = NotificationAppsViewModel(settings)
        vm.setAppEnabled("com.example.chat", false)
        vm.setSendNotifications(true)
        vm.setRespectDoNotDisturb(true)
        assertEquals(listOf("app:com.example.chat:false", "send:true", "dnd:true"), settings.calls)
    }

    @Test
    fun `app detail maps channels and the only-notified filter hides silent channels and empty groups`() = runTest(main.dispatcher) {
        val vm = AppDetailViewModel("com.example.chat", settings)
        vm.state.launchIn(backgroundScope)
        assertFalse(vm.state.value.loading, "unknown app resolves to a non-loading empty state")
        assertEquals("", vm.state.value.name)

        settings.channelsByPackage.value = mapOf(
            "com.example.chat" to AppChannels(
                packageName = "com.example.chat", name = "Chat", enabled = true, allowDuplicates = false, sendImages = true,
                groups = listOf(
                    ChannelGroupRow("g1", "Messages", listOf(ChannelRow("c1", "Direct", true, 4), ChannelRow("c2", "Groups", false, 0))),
                    ChannelGroupRow("g2", null, listOf(ChannelRow("c3", "Promos", false, 0))),
                ),
            ),
        )
        assertEquals("Chat", vm.state.value.name)
        assertEquals(2, vm.state.value.visibleGroups.size)

        vm.setOnlyNotified(true)
        val visible = vm.state.value.visibleGroups
        assertEquals(1, visible.size)
        assertEquals(listOf("c1"), visible.single().channels.map { it.id })

        vm.setChannelEnabled("c1", false)
        vm.setAllowDuplicates(true)
        vm.setSendImages(false)
        vm.setEnabled(false)
        assertEquals(
            listOf("channel:com.example.chat:c1:false", "dup:com.example.chat:true", "img:com.example.chat:false", "app:com.example.chat:false"),
            settings.calls,
        )
    }

    @Test
    fun `system apps without notifications are hidden until asked for`() = runTest(main.dispatcher) {
        val quietSystem = AppRow("com.android.accessibility", "Accessibility Menu", enabled = true, notificationCount = 0, system = true)
        val noisySystem = AppRow("com.android.messaging", "Messages", enabled = true, notificationCount = 5, system = true)
        val vm = NotificationAppsViewModel(settings)
        vm.state.launchIn(backgroundScope)
        settings.appsFlow.value = listOf(chat, quietSystem, noisySystem)
        assertEquals(listOf(chat, noisySystem), vm.state.value.filteredApps)
        assertEquals(1, vm.state.value.hiddenSystemCount)
        vm.setShowSystem(true)
        assertEquals(3, vm.state.value.filteredApps.size)
        assertEquals(0, vm.state.value.hiddenSystemCount)
    }

    @Test
    fun `sort by name, count or most recent`() = runTest(main.dispatcher) {
        val a = AppRow("a", "alpha", enabled = true, notificationCount = 1, lastNotified = 300)
        val b = AppRow("b", "Bravo", enabled = true, notificationCount = 9, lastNotified = 100)
        val c = AppRow("c", "charlie", enabled = true, notificationCount = 4, lastNotified = 200)
        val vm = NotificationAppsViewModel(settings)
        vm.state.launchIn(backgroundScope)
        settings.appsFlow.value = listOf(c, a, b)
        assertEquals(listOf("alpha", "Bravo", "charlie"), vm.state.value.filteredApps.map { it.name })
        vm.setSort(AppSort.Count)
        assertEquals(listOf("Bravo", "charlie", "alpha"), vm.state.value.filteredApps.map { it.name })
        vm.setSort(AppSort.Recent)
        assertEquals(listOf("alpha", "charlie", "Bravo"), vm.state.value.filteredApps.map { it.name })
    }

    @Test
    fun `progress switch reflects prefs and writes back`() = runTest(main.dispatcher) {
        val vm = NotificationAppsViewModel(settings)
        vm.state.launchIn(backgroundScope)
        assertTrue(vm.state.value.skipProgress)
        settings.prefsFlow.value = NotificationPrefs(skipProgress = false)
        assertFalse(vm.state.value.skipProgress)
        vm.setSkipProgress(true)
        assertEquals(listOf("progress:true"), settings.calls)
    }
}
