package com.lazydevs.gravel.ui.apps

import com.lazydevs.gravel.apps.AppListBackup
import com.lazydevs.gravel.apps.LockerAppKind
import com.lazydevs.gravel.apps.LockerAppRow
import com.lazydevs.gravel.testing.FakeLockerRepository
import com.lazydevs.gravel.testing.FakeStoreRepository
import com.lazydevs.gravel.testing.MainDispatcherRule
import com.lazydevs.gravel.testing.storeApp
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppsUpdatesAndBackupTest {
    @get:Rule val main = MainDispatcherRule()
    private val locker = FakeLockerRepository()
    private val store = FakeStoreRepository()
    private val strings = AppsViewModel.Strings({ "ok $it" }, { "fail $it" }, { "gone $it" }, { "stuck $it" }, { "unreadable" })

    private fun row(id: String, version: String?, system: Boolean = false) =
        LockerAppRow(id, "App $id", "dev", version, LockerAppKind.Watchface, sideloaded = true, system = system)

    @Test
    fun `update check flags only apps the store has newer`() = runTest(main.dispatcher) {
        locker.appsFlow.value = listOf(row("a", "1.0"), row("b", "2.0"), row("sys", "1.0", system = true))
        store.byUuid["a"] = storeApp("sa", "App a", uuid = "a", version = "1.1")
        store.byUuid["b"] = storeApp("sb", "App b", uuid = "b", version = "2.0")
        store.byUuid["sys"] = storeApp("ss", "sys", uuid = "sys", version = "9.9")
        val vm = AppsViewModel(locker, strings, store)
        vm.state.launchIn(backgroundScope)
        vm.checkForUpdates()
        val upd = vm.state.value.updates
        assertTrue(upd.checked)
        assertFalse(upd.checking)
        assertEquals(setOf("a"), upd.available.keys, "system apps are not checked")
        vm.update("a")
        assertEquals(listOf("sa"), store.installed)
        assertEquals("ok App a", vm.state.value.message)
        assertTrue(vm.state.value.updates.available.isEmpty())
    }

    @Test
    fun `restore installs missing apps and counts the rest`() = runTest(main.dispatcher) {
        locker.appsFlow.value = listOf(row("have", "1.0"))
        store.byUuid["want"] = storeApp("sw", "Want", uuid = "want")
        val vm = AppBackupViewModel(locker, store)
        val json = AppListBackup.export(listOf(row("have", "1.0"), row("want", "1.0"), row("gone", "1.0")))
        vm.restore(json)
        val r = vm.restore.value
        assertTrue(r.finished)
        assertEquals(3, r.total)
        assertEquals(1, r.installed)
        assertEquals(1, r.skipped)
        assertEquals(1, r.missing)
        assertEquals(listOf("sw"), store.installed)
        vm.restore("garbage")
        assertTrue(vm.restore.value.invalid)
    }
}
