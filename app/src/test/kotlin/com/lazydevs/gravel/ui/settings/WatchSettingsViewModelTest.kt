package com.lazydevs.gravel.ui.settings

import com.lazydevs.gravel.settings.ChoiceOption
import com.lazydevs.gravel.settings.PrefRow
import com.lazydevs.gravel.settings.VibeOverrides
import com.lazydevs.gravel.testing.FakeWatchSettingsRepository
import com.lazydevs.gravel.testing.MainDispatcherRule
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class WatchSettingsViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val repo = FakeWatchSettingsRepository()

    @Test
    fun `state mirrors prefs and vibration overrides`() = runTest(main.dispatcher) {
        val vm = WatchSettingsViewModel(repo)
        vm.state.launchIn(backgroundScope)
        repo.prefsFlow.value = listOf(
            PrefRow.Toggle("lightEnabled", "Backlight", true),
            PrefRow.Choice("systemTextSize", "Text Size", listOf(ChoiceOption(0, "Default"), ChoiceOption(1, "Large")), 1),
        )
        repo.vibesFlow.value = VibeOverrides(listOf("Standard", "Pulses"), "Pulses", null)
        assertFalse(vm.state.value.loading)
        assertEquals(2, vm.state.value.prefs.size)
        assertEquals("Pulses", vm.state.value.vibes.notification)
    }

    @Test
    fun `every setter is forwarded with its id`() {
        val vm = WatchSettingsViewModel(repo)
        vm.setToggle("a", false); vm.setChoice("b", 2); vm.setNumber("c", 1500); vm.setColor("d", 0xFF8000u)
        vm.setNotificationVibe("SOS"); vm.setCalendarVibe(null)
        vm.setShortcut("qlUp", "0000-1"); vm.setSchedule("dndWeekdaySchedule", 22, 0, 7, 30)
        assertEquals(
            listOf("toggle:a:false", "choice:b:2", "number:c:1500", "color:d:ff8000", "nvibe:SOS", "cvibe:null", "shortcut:qlUp:0000-1", "schedule:dndWeekdaySchedule:22:0-7:30"),
            repo.calls,
        )
    }
}
