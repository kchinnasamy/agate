package com.lazydevs.gravel.ui.watches

import com.lazydevs.gravel.core.Screenshot
import com.lazydevs.gravel.testing.FakeWatchRepository
import com.lazydevs.gravel.testing.MainDispatcherRule
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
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

    @Test
    fun `pairing asks for the companion link once the watch has connected`() = runTest(main.dispatcher) {
        val repo = FakeWatchRepository()
        val companion = com.lazydevs.gravel.testing.FakeCompanionLink(linked = false, dialog = com.lazydevs.gravel.testing.fakeIntentSender())
        val vm = WatchesViewModel(repo, companion = companion)
        val shown = mutableListOf<android.content.IntentSender>()
        vm.linkRequests.onEach { shown += it }.launchIn(backgroundScope)
        vm.pair("aa:bb")
        runCurrent()   // not advanceUntilIdle: that would run the clock past the connect timeout
        assertEquals(0, companion.linkRequests, "not before it connects")
        repo.list.value = listOf(com.lazydevs.gravel.core.WatchSummary("aa:bb", "Pebble", paired = true, link = com.lazydevs.gravel.core.WatchLink.Connected))
        advanceUntilIdle()
        assertEquals(1, companion.linkRequests)
        assertEquals("aa:bb", companion.lastLinkAddress)
        assertEquals(1, shown.size)
    }
}
