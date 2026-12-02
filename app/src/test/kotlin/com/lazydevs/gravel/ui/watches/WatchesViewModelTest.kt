package com.lazydevs.gravel.ui.watches

import com.lazydevs.gravel.core.WatchLink
import com.lazydevs.gravel.core.WatchSummary
import com.lazydevs.gravel.testing.FakeWatchRepository
import com.lazydevs.gravel.testing.MainDispatcherRule
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WatchesViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val repo = FakeWatchRepository()

    @Test
    fun `paired and nearby watches are split, scanning and bluetooth are mirrored`() = runTest(main.dispatcher) {
        val vm = WatchesViewModel(repo)
        vm.state.launchIn(backgroundScope)
        repo.list.value = listOf(
            WatchSummary("a", "Pebble A", paired = true, link = WatchLink.Connected, firmware = "v4.46.0"),
            WatchSummary("b", "Pebble B", paired = false, link = WatchLink.Disconnected),
            WatchSummary("c", "Pebble C", paired = false, link = WatchLink.Connecting),
        )
        repo.bluetoothOn.value = false

        assertEquals(listOf("a"), vm.state.value.known.map { it.id })
        assertEquals(listOf("b", "c"), vm.state.value.nearby.map { it.id })
        assertFalse(vm.state.value.bluetoothOn)
        assertFalse(vm.state.value.scanning)
    }

    @Test
    fun `toggleScan starts then stops, and actions are forwarded by id`() = runTest(main.dispatcher) {
        val vm = WatchesViewModel(repo)
        vm.state.launchIn(backgroundScope)
        vm.toggleScan()
        assertTrue(vm.state.value.scanning)
        vm.toggleScan()
        assertFalse(vm.state.value.scanning)
        vm.connect("b")
        vm.disconnect("a")
        vm.forget("a")
        assertEquals(listOf("startScan", "stopScan", "connect:b", "disconnect:a", "forget:a"), repo.calls)
    }
}
