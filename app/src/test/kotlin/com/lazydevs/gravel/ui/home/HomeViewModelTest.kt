package com.lazydevs.gravel.ui.home

import android.content.IntentSender
import com.lazydevs.gravel.core.WatchLink
import com.lazydevs.gravel.core.WatchSummary
import com.lazydevs.gravel.testing.FakeBluetoothAccess
import com.lazydevs.gravel.testing.FakeCalendarAccess
import com.lazydevs.gravel.testing.FakeCallAccess
import com.lazydevs.gravel.testing.FakeWeatherAccess
import com.lazydevs.gravel.testing.FakeWeatherRepository
import com.lazydevs.gravel.testing.FakeCompanionLink
import com.lazydevs.gravel.testing.FakeNotificationsStatus
import com.lazydevs.gravel.testing.FakeVoiceStatus
import com.lazydevs.gravel.testing.FakeWatchRepository
import com.lazydevs.gravel.testing.MainDispatcherRule
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import com.lazydevs.gravel.testing.fakeIntentSender
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HomeViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private val watches = FakeWatchRepository()
    private val notifications = FakeNotificationsStatus()
    private val calendar = FakeCalendarAccess()
    private val voice = FakeVoiceStatus()
    private val companion = FakeCompanionLink()
    private val calls = FakeCallAccess()
    private val weather = FakeWeatherAccess()
    private val weatherRepo = FakeWeatherRepository()
    private val bluetooth = FakeBluetoothAccess()

    private fun vm() = HomeViewModel(watches, notifications, calendar, voice, companion, calls, weather, weatherRepo, bluetooth)

    private fun paired(id: String, link: WatchLink) = WatchSummary(id, "Pebble $id", paired = true, link = link)
    private fun nearby(id: String) = WatchSummary(id, "Pebble $id", paired = false, link = WatchLink.Disconnected)

    @Test
    fun `lost pairing surfaces on the paired status`() {
        val lost = paired("a", WatchLink.Disconnected).copy(pairingLost = true)
        assertEquals(WatchStatus.Paired(1, pairingLost = true), listOf(lost).toStatus())
        assertEquals(WatchStatus.Paired(2), listOf(paired("a", WatchLink.Disconnected), paired("b", WatchLink.Disconnected)).toStatus())
    }

    @Test
    fun `without the Bluetooth grant the hero shows paired, not connecting`() = runTest(main.dispatcher) {
        bluetooth.granted = false
        val vm = vm()
        vm.state.launchIn(backgroundScope)
        watches.list.value = listOf(paired("a", WatchLink.Connecting))
        assertEquals(WatchStatus.Paired(1), vm.state.value.watch)
        bluetooth.granted = true
        vm.refreshGrants()
        assertEquals(WatchStatus.Connecting, vm.state.value.watch)
    }

    @Test
    fun `watch status mapping`() {
        assertEquals(WatchStatus.None, emptyList<WatchSummary>().toStatus())
        assertEquals(WatchStatus.None, listOf(nearby("x")).toStatus(), "a nearby watch is not a paired one")
        assertEquals(WatchStatus.Paired(2), listOf(paired("a", WatchLink.Disconnected), paired("b", WatchLink.Disconnected)).toStatus())
        assertEquals(WatchStatus.Connecting, listOf(paired("a", WatchLink.Connecting), paired("b", WatchLink.Disconnected)).toStatus())
        assertEquals(WatchStatus.Connected(listOf("Pebble a")), listOf(paired("a", WatchLink.Connected), paired("b", WatchLink.Connecting)).toStatus())
    }

    @Test
    fun `state reflects watches and grants, and refreshGrants re-reads them`() = runTest(main.dispatcher) {
        val vm = vm()
        vm.state.launchIn(backgroundScope)
        watches.list.value = listOf(paired("a", WatchLink.Connected))
        assertEquals(WatchStatus.Connected(listOf("Pebble a")), vm.state.value.watch)
        assertFalse(vm.state.value.notificationsGranted)

        notifications.granted = true
        calendar.granted = true
        calls.granted = true
        vm.refreshGrants()
        assertTrue(vm.state.value.notificationsGranted)
        assertTrue(vm.state.value.calendarGranted)
        assertTrue(vm.state.value.callsGranted)
        assertEquals(1, calls.grantedCalls, "call grant seen on resume tells libpebble3")
        vm.refreshGrants()
        assertEquals(1, calls.grantedCalls, "only on the transition")
    }

    @Test
    fun `bluetooth grant surfaces on home and starts the service once granted`() = runTest(main.dispatcher) {
        bluetooth.granted = false
        val vm = vm()
        vm.state.launchIn(backgroundScope)
        assertFalse(vm.state.value.bluetoothGranted)

        vm.onBluetoothPermissionResult()
        assertEquals(0, bluetooth.grantedCalls, "still denied: nothing to start")

        bluetooth.granted = true
        vm.onBluetoothPermissionResult()
        assertTrue(vm.state.value.bluetoothGranted)
        assertEquals(1, bluetooth.grantedCalls)
    }

    @Test
    fun `bluetooth granted in system settings starts the service on resume`() = runTest(main.dispatcher) {
        bluetooth.granted = false
        val vm = vm()
        vm.state.launchIn(backgroundScope)
        vm.refreshGrants()
        assertEquals(0, bluetooth.grantedCalls)
        bluetooth.granted = true
        vm.refreshGrants()
        vm.refreshGrants()
        assertEquals(1, bluetooth.grantedCalls, "once, on the transition")
        assertTrue(vm.state.value.bluetoothGranted)
    }

    @Test
    fun `calendar grant tells libpebble3 only when actually granted`() {
        val vm = vm()
        vm.onCalendarPermissionResult()
        assertEquals(0, calendar.grantedCalls)
        calendar.granted = true
        vm.onCalendarPermissionResult()
        assertEquals(1, calendar.grantedCalls)
    }

    @Test
    fun `dictation without the mic permission does nothing`() = runTest(main.dispatcher) {
        vm().onVoicePermissionResult()
        assertEquals(0, voice.starts)
        assertEquals(0, companion.linkRequests)
    }

    @Test
    fun `dictation when already linked starts the service straight away`() = runTest(main.dispatcher) {
        voice.permissionGranted = true
        companion.linked = true
        vm().onVoicePermissionResult()
        assertEquals(1, voice.starts)
        assertEquals(0, companion.linkRequests)
        assertEquals(1, companion.dialogClosed, "reconnect/presence hook still runs")
    }

    @Test
    fun `dictation when not linked shows the companion dialog first, then starts after it closes`() = runTest(main.dispatcher) {
        voice.permissionGranted = true
        companion.dialog = fakeIntentSender()
        val vm = vm()
        val shown = mutableListOf<IntentSender>()
        vm.linkRequests.onEach { shown += it }.launchIn(backgroundScope)

        vm.onVoicePermissionResult()
        assertEquals(1, shown.size)
        assertEquals(0, voice.starts, "must wait for the dialog")

        vm.onCompanionLinkResult()
        assertEquals(1, companion.dialogClosed)
        assertEquals(1, voice.starts)

        vm.onCompanionLinkResult()
        assertEquals(1, voice.starts, "a later dialog (e.g. from calls) must not restart dictation")
    }

    @Test
    fun `call permissions trigger the companion link only when granted and not yet linked`() = runTest(main.dispatcher) {
        val vm = vm()
        val shown = mutableListOf<IntentSender>()
        vm.linkRequests.onEach { shown += it }.launchIn(backgroundScope)

        vm.onCallPermissionResult()
        assertEquals(0, companion.linkRequests, "denied: no dialog")
        assertEquals(0, calls.grantedCalls, "denied: libpebble3 not told")

        calls.granted = true
        companion.dialog = fakeIntentSender()
        vm.onCallPermissionResult()
        assertEquals(1, shown.size)
        assertEquals(1, calls.grantedCalls, "granted: contacts sync kicked")

        companion.linked = true
        vm.onCallPermissionResult()
        assertEquals(1, shown.size, "already linked: no second dialog")
    }

    @Test
    fun `background location shows as a second step and refreshes weather once granted`() = runTest(main.dispatcher) {
        weather.granted = true
        weather.backgroundGranted = false
        val vm = vm()
        vm.state.launchIn(backgroundScope)
        assertTrue(vm.state.value.weatherGranted)
        assertFalse(vm.state.value.weatherBackgroundGranted)

        vm.onBackgroundLocationResult()
        assertEquals(0, weatherRepo.refreshes, "still denied: no refresh")

        weather.backgroundGranted = true
        vm.onBackgroundLocationResult()
        assertTrue(vm.state.value.weatherBackgroundGranted)
        assertEquals(1, weatherRepo.refreshes)
    }

    @Test
    fun `other companion apps and an available firmware show on home`() = runTest(main.dispatcher) {
        val firmware = com.lazydevs.gravel.testing.FakeFirmwareRepository()
        val vm = HomeViewModel(watches, notifications, calendar, voice, companion, calls, weather, weatherRepo, bluetooth, firmware)
        vm.state.launchIn(backgroundScope)
        watches.otherApps.value = listOf("Core Devices")
        firmware.stateFlow.value = com.lazydevs.gravel.firmware.FirmwareState(watchName = "Pebble", version = "v4.46.0", update = com.lazydevs.gravel.firmware.UpdateCheck.Available("v4.47.3", ""))
        assertEquals(listOf("Core Devices"), vm.state.value.otherCompanions)
        assertEquals("v4.47.3", vm.state.value.firmwareAvailable)
    }

    @Test
    fun `a missing companion link shows under calls and can be requested again`() = runTest(main.dispatcher) {
        calls.granted = true
        companion.linked = false
        companion.dialog = fakeIntentSender()
        val vm = vm()
        vm.state.launchIn(backgroundScope)
        val shown = mutableListOf<IntentSender>()
        vm.linkRequests.onEach { shown += it }.launchIn(backgroundScope)
        assertFalse(vm.state.value.companionLinked)
        vm.linkCompanion()
        assertEquals(1, shown.size)
        companion.linked = true
        vm.onCompanionLinkResult()
        assertTrue(vm.state.value.companionLinked)
    }

    @Test
    fun `weather summary and grant surface on home`() = runTest(main.dispatcher) {
        weather.granted = true
        val vm = vm()
        vm.state.launchIn(backgroundScope)
        weatherRepo.stateFlow.value = com.lazydevs.gravel.weather.WeatherState(locationName = "Berkeley", currentTemp = 12, fahrenheit = false, lastUpdated = 1L)
        assertEquals(true, vm.state.value.weatherGranted)
        assertEquals("12°C · Berkeley", vm.state.value.weatherSummary)
        vm.onWeatherPermissionResult()
        assertEquals(1, weatherRepo.refreshes)
    }
}
