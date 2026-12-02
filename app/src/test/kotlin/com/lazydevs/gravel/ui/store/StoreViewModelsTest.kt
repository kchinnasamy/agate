package com.lazydevs.gravel.ui.store

import com.lazydevs.gravel.apps.InstallResult
import com.lazydevs.gravel.apps.LockerAppKind
import com.lazydevs.gravel.apps.LockerAppRow
import com.lazydevs.gravel.store.StoreCollection
import com.lazydevs.gravel.store.StoreHome
import com.lazydevs.gravel.testing.FakeLockerRepository
import com.lazydevs.gravel.testing.FakeStoreRepository
import com.lazydevs.gravel.testing.MainDispatcherRule
import com.lazydevs.gravel.testing.storeApp
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StoreViewModelsTest {
    @get:Rule val main = MainDispatcherRule()
    private val repo = FakeStoreRepository()

    @Test
    fun `shelves load per type and search is debounced`() = runTest(main.dispatcher) {
        repo.homes[LockerAppKind.Watchface] = StoreHome(listOf(StoreCollection("Picks", "picks", listOf(storeApp("f1")), null)))
        repo.homes[LockerAppKind.Watchapp] = StoreHome(listOf(StoreCollection("Tools", "tools", listOf(storeApp("a1")), null)))
        val vm = StoreViewModel(repo)
        vm.state.launchIn(backgroundScope)
        advanceTimeBy(1)
        assertEquals(listOf("Picks"), vm.state.value.collections.map { it.name })
        vm.setKind(LockerAppKind.Watchapp)
        advanceTimeBy(1)
        assertEquals(listOf("Tools"), vm.state.value.collections.map { it.name })

        repo.searchHits = listOf(storeApp("hit"))
        vm.setQuery("w"); vm.setQuery("we"); vm.setQuery("wea")
        advanceTimeBy(100)
        assertEquals(emptyList<String>(), repo.searches)
        advanceTimeBy(400)
        assertEquals(listOf("wea"), repo.searches)
        assertEquals(listOf("hit"), vm.state.value.results?.map { it.id })
        vm.setQuery("")
        assertNull(vm.state.value.results)
    }

    @Test
    fun `detail knows compatibility, installed state, and installs once`() = runTest(main.dispatcher) {
        val locker = FakeLockerRepository()
        repo.apps["x"] = storeApp("x", platforms = setOf("aplite"))
        val incompatible = StoreAppViewModel(repo, locker, "x")
        incompatible.state.launchIn(backgroundScope)
        advanceTimeBy(1)
        assertFalse(incompatible.state.value.compatible)

        repo.apps["y"] = storeApp("y", platforms = setOf("gabbro"), uuid = "UUID-Y")
        val vm = StoreAppViewModel(repo, locker, "y")
        vm.state.launchIn(backgroundScope)
        advanceTimeBy(1)
        assertTrue(vm.state.value.compatible)
        assertEquals(InstallPhase.Idle, vm.state.value.phase)
        vm.install()
        advanceTimeBy(1)
        assertEquals(listOf("y"), repo.installed)
        assertEquals(InstallPhase.Installed, vm.state.value.phase)

        // Already in the locker (case-insensitive uuid) reads as installed without any action.
        locker.appsFlow.value = listOf(LockerAppRow("uuid-y", "Y", "dev", null, LockerAppKind.Watchface, sideloaded = true, system = false))
        val again = StoreAppViewModel(repo, locker, "y")
        again.state.launchIn(backgroundScope)
        advanceTimeBy(1)
        assertEquals(InstallPhase.Installed, again.state.value.phase)

        repo.installResult = InstallResult.Failed("boom")
        repo.apps["z"] = storeApp("z")
        val failing = StoreAppViewModel(repo, locker, "z")
        failing.state.launchIn(backgroundScope)
        advanceTimeBy(1)
        failing.install()
        advanceTimeBy(1)
        assertEquals(InstallPhase.Failed, failing.state.value.phase)
        assertEquals("boom", failing.state.value.message)
    }
}
