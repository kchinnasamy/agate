package com.lazydevs.gravel.ui.developer

import com.lazydevs.gravel.testing.FakeDeveloperRepository
import com.lazydevs.gravel.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DeveloperViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val repo = FakeDeveloperRepository()

    @Test
    fun `endpoint is the wifi address with the dev-connection port, only when known`() = runTest(main.dispatcher) {
        val vm = DeveloperViewModel(repo) {}
        vm.state.launchIn(backgroundScope)
        assertNull(vm.state.value.endpoint)
        repo.phoneAddress.value = "192.168.1.20"
        assertEquals("192.168.1.20:9000", vm.state.value.endpoint)
        repo.watchConnected.value = true
        repo.error.value = "port busy"
        assertTrue(vm.state.value.watchConnected)
        assertEquals("port busy", vm.state.value.devConnectionError)
    }

    @Test
    fun `switch starts and stops the developer connection`() = runTest(main.dispatcher) {
        val vm = DeveloperViewModel(repo) {}
        vm.state.launchIn(backgroundScope)
        vm.setDevConnection(true)
        assertTrue(vm.state.value.devConnectionActive)
        vm.setDevConnection(false)
        assertFalse(vm.state.value.devConnectionActive)
        assertEquals(listOf("start", "stop"), repo.calls)
    }

    @Test
    fun `export shows progress while the bundle is produced`() = runTest(main.dispatcher) {
        val gate = CompletableDeferred<Unit>()
        var exported = 0
        val vm = DeveloperViewModel(repo) { gate.await(); exported++ }
        vm.state.launchIn(backgroundScope)
        vm.exportLogs()
        assertTrue(vm.state.value.exporting)
        gate.complete(Unit)
        assertFalse(vm.state.value.exporting)
        assertEquals(1, exported)
    }
}
