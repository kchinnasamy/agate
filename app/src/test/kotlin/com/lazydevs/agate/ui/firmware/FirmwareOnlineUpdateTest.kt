package com.lazydevs.agate.ui.firmware

import com.lazydevs.agate.firmware.FirmwareState
import com.lazydevs.agate.firmware.UpdateCheck
import com.lazydevs.agate.testing.FakeFirmwareRepository
import com.lazydevs.agate.testing.MainDispatcherRule
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FirmwareOnlineUpdateTest {
    @get:Rule val main = MainDispatcherRule()
    private val repo = FakeFirmwareRepository()

    @Test
    fun `check asks the repository`() = runTest(main.dispatcher) {
        val vm = FirmwareViewModel(repo)
        vm.checkForUpdate()
        assertEquals(1, repo.checks)
    }

    @Test
    fun `online install waits for confirmation and can be cancelled`() = runTest(main.dispatcher) {
        val vm = FirmwareViewModel(repo)
        vm.state.launchIn(backgroundScope)
        repo.stateFlow.value = FirmwareState(watchName = "Pebble", version = "v4.27.5", update = UpdateCheck.Available("v4.27.6", "notes"))
        vm.requestUpdate()
        assertTrue(vm.state.value.pendingUpdate)
        assertEquals(0, repo.onlineInstalls)
        vm.cancel()
        assertFalse(vm.state.value.pendingUpdate)
        vm.requestUpdate()
        vm.confirmInstall()
        assertEquals(1, repo.onlineInstalls)
        assertFalse(vm.state.value.pendingUpdate)
        assertTrue(repo.installed.isEmpty(), "no file install happened")
    }
}
