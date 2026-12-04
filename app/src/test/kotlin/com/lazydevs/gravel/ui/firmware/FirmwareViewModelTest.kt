package com.lazydevs.gravel.ui.firmware

import com.lazydevs.gravel.firmware.FirmwareState
import com.lazydevs.gravel.firmware.FwStatus
import com.lazydevs.gravel.testing.FakeFirmwareRepository
import com.lazydevs.gravel.testing.MainDispatcherRule
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FirmwareViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val repo = FakeFirmwareRepository()

    @Test
    fun `only a pbz becomes pending, and nothing installs before confirmation`() = runTest(main.dispatcher) {
        val vm = FirmwareViewModel(repo)
        vm.state.launchIn(backgroundScope)
        vm.offer(null, "unreadable", "notpbz")
        assertEquals("unreadable", vm.state.value.message)
        vm.offer(kotlinx.io.files.Path("app.pbw"), "unreadable", "notpbz")
        assertEquals("notpbz", vm.state.value.message)
        assertNull(vm.state.value.pending)

        vm.offer(kotlinx.io.files.Path("fw.pbz"), "unreadable", "notpbz")
        assertEquals("fw.pbz", vm.state.value.pending?.name)
        assertEquals(emptyList<String>(), repo.installed)

        vm.cancel()
        assertNull(vm.state.value.pending)
        vm.offer(kotlinx.io.files.Path("fw.pbz"), "unreadable", "notpbz")
        vm.confirmInstall()
        assertNull(vm.state.value.pending)
        assertEquals(listOf("fw.pbz"), repo.installed)
    }

    @Test
    fun `firmware state flows through`() = runTest(main.dispatcher) {
        val vm = FirmwareViewModel(repo)
        vm.state.launchIn(backgroundScope)
        repo.stateFlow.value = FirmwareState("Pebble 7DA1", "v4.46.0", inRecovery = false, status = FwStatus.InProgress(0.4f))
        assertEquals(FwStatus.InProgress(0.4f), vm.state.value.firmware.status)
        val downloading = FwStatus.Starting("https://example.org/fw/normal_obelix_pvt_v4.47.3.pbz", 0.25f)
        repo.stateFlow.value = FirmwareState("Pebble 7DA1", "v4.46.0", status = downloading)
        assertEquals(downloading, vm.state.value.firmware.status)
        assertEquals("v4.46.0", vm.state.value.firmware.version)
    }
}
