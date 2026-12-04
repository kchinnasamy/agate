package com.lazydevs.gravel.ui.watches

import com.lazydevs.gravel.core.Screenshot
import com.lazydevs.gravel.testing.FakeWatchRepository
import com.lazydevs.gravel.testing.MainDispatcherRule
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals

class WatchesToolsTest {
    @get:Rule val main = MainDispatcherRule()

    @Test
    fun `rename forwards and screenshot reports where it went or that it failed`() = runTest(main.dispatcher) {
        val repo = FakeWatchRepository()
        val vm = WatchesViewModel(repo, saveScreenshot = { "Pictures/Gravel/x.png" })
        val seen = mutableListOf<WatchesMessage>()
        vm.messages.onEach { seen += it }.launchIn(backgroundScope)
        vm.rename("a", "Office watch")
        vm.screenshot("a")                       // repo returns nothing: failed
        advanceUntilIdle()
        repo.screenshotResult = Screenshot(2, 1, intArrayOf(0, 0))
        vm.screenshot("a")
        advanceUntilIdle()
        assertEquals(listOf("rename:a:Office watch", "screenshot:a", "screenshot:a"), repo.calls)
        assertEquals(listOf(WatchesMessage.ScreenshotFailed, WatchesMessage.ScreenshotSaved("Pictures/Gravel/x.png")), seen)
    }
}
