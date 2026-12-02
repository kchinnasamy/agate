package com.lazydevs.gravel.ui.config

import com.lazydevs.gravel.apps.ConfigPage
import com.lazydevs.gravel.testing.FakeLockerRepository
import com.lazydevs.gravel.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals

class ConfigViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val repo = FakeLockerRepository()

    @Test
    fun `shows the page url, or why there is none`() = runTest(main.dispatcher) {
        assertEquals(ConfigState.Page("https://example.com/config"), ConfigViewModel("u1", repo).state.value)
        repo.configPage = ConfigPage.Unavailable("No watch connected")
        assertEquals(ConfigState.Unavailable("No watch connected"), ConfigViewModel("u2", repo).state.value)
        assertEquals(listOf("config:u1", "config:u2"), repo.calls)
    }

    @Test
    fun `closing delivers non-blank data to the app and finishes either way`() = runTest(main.dispatcher) {
        val vm = ConfigViewModel("u1", repo)
        vm.pageClosed("")
        assertEquals(ConfigState.Done, vm.state.value)
        val vm2 = ConfigViewModel("u1", repo)
        vm2.pageClosed("%7B%22a%22%3A1%7D")
        assertEquals(ConfigState.Done, vm2.state.value)
        assertEquals(listOf("config:u1", "config:u1", "closed:u1:%7B%22a%22%3A1%7D"), repo.calls)
    }
}
