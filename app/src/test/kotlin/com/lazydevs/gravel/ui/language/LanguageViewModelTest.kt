package com.lazydevs.gravel.ui.language

import com.lazydevs.gravel.language.LanguagePackRow
import com.lazydevs.gravel.language.LanguageRepository
import com.lazydevs.gravel.language.LanguageState
import com.lazydevs.gravel.testing.MainDispatcherRule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LanguageViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private class FakeLanguageRepository : LanguageRepository {
        val stateFlow = MutableStateFlow(LanguageState())
        var packList = listOf(LanguagePackRow(1, "de_DE", "Deutsch", 3, active = false))
        val calls = mutableListOf<String>()
        override val state: Flow<LanguageState> = stateFlow
        override suspend fun packs() = packList
        override suspend fun activate(slot: Int?): Boolean { calls += "activate:$slot"; packList = packList.map { it.copy(active = it.slot == slot) }; return true }
        override suspend fun remove(slot: Int): Boolean { calls += "remove:$slot"; packList = packList.filter { it.slot != slot }; return true }
        override suspend fun install(pbl: kotlinx.io.files.Path) { calls += "install:${pbl.name}" }
    }

    @Test
    fun `packs load on connect and refresh after changes`() = runTest(main.dispatcher) {
        val repo = FakeLanguageRepository()
        val vm = LanguageViewModel(repo)
        vm.state.launchIn(backgroundScope)
        vm.observe()
        repo.stateFlow.value = LanguageState(connected = true)
        assertEquals(listOf("Deutsch"), vm.state.value.packs.map { it.name })
        vm.activate(1, "failed")
        assertEquals(true, vm.state.value.packs.single().active)
        vm.remove(1, "failed")
        assertEquals(emptyList(), vm.state.value.packs)
        assertEquals(listOf("activate:1", "remove:1"), repo.calls)
        assertNull(vm.state.value.message)
    }

    @Test
    fun `only pbl files are installed`() = runTest(main.dispatcher) {
        val repo = FakeLanguageRepository()
        val vm = LanguageViewModel(repo)
        vm.state.launchIn(backgroundScope)
        vm.install(kotlinx.io.files.Path("x.pbw"), "unreadable", "not a pack")
        assertEquals("not a pack", vm.state.value.message)
        vm.install(kotlinx.io.files.Path("de.pbl"), "unreadable", "not a pack")
        assertEquals(listOf("install:de.pbl"), repo.calls)
    }
}
