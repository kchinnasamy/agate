package com.lazydevs.gravel.ui.apps

import com.lazydevs.gravel.apps.InstallResult
import com.lazydevs.gravel.apps.LockerAppKind
import com.lazydevs.gravel.apps.LockerAppRow
import com.lazydevs.gravel.testing.FakeLockerRepository
import com.lazydevs.gravel.testing.MainDispatcherRule
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AppsViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val repo = FakeLockerRepository()
    private val strings = AppsViewModel.Strings(
        installed = { "ok $it" }, installFailed = { "fail $it" }, removed = { "gone $it" }, removeFailed = { "stuck $it" },
        unreadable = { "unreadable" },
    )

    private val face = LockerAppRow("f", "Readout", "Lazy Devs", "1.0", LockerAppKind.Watchface, sideloaded = true, system = false)
    private val app = LockerAppRow("a", "Settings", "Pebble", null, LockerAppKind.Watchapp, sideloaded = false, system = true)

    @Test
    fun `locker is split into watchfaces and apps`() = runTest(main.dispatcher) {
        val vm = AppsViewModel(repo, strings)
        vm.state.launchIn(backgroundScope)
        repo.appsFlow.value = listOf(app, face)
        assertEquals(listOf(face), vm.state.value.watchfaces)
        assertEquals(listOf(app), vm.state.value.watchapps)
    }

    @Test
    fun `install reports success or failure once and clears the progress marker`() = runTest(main.dispatcher) {
        val vm = AppsViewModel(repo, strings)
        vm.state.launchIn(backgroundScope)
        vm.install(kotlinx.io.files.Path("x.pbw"))
        assertEquals("ok x.pbw", vm.state.value.message)
        assertNull(vm.state.value.installing)
        vm.messageShown()
        assertNull(vm.state.value.message)

        repo.installResult = InstallResult.Failed("bad zip")
        vm.install(kotlinx.io.files.Path("y.pbw"))
        assertEquals("fail bad zip", vm.state.value.message)
        assertEquals(listOf("install:x.pbw", "install:y.pbw"), repo.calls)
    }

    @Test
    fun `installFrom reports an unreadable source and otherwise installs the resolved file`() = runTest(main.dispatcher) {
        val vm = AppsViewModel(repo, strings)
        vm.state.launchIn(backgroundScope)
        vm.installFrom { null }
        assertEquals("unreadable", vm.state.value.message)
        assertEquals(emptyList<String>(), repo.calls)
        vm.installFrom { kotlinx.io.files.Path("z.pbw") }
        assertEquals("ok z.pbw", vm.state.value.message)
        assertEquals(listOf("install:z.pbw"), repo.calls)
    }

    @Test
    fun `remove and launch are forwarded, remove reports the outcome`() = runTest(main.dispatcher) {
        val vm = AppsViewModel(repo, strings)
        vm.state.launchIn(backgroundScope)
        vm.launch("f")
        vm.remove("f", "Readout")
        assertEquals("gone Readout", vm.state.value.message)
        repo.removeResult = false
        vm.remove("a", "Settings")
        assertEquals("stuck Settings", vm.state.value.message)
        assertEquals(listOf("launch:f", "remove:f", "remove:a"), repo.calls)
    }
}
