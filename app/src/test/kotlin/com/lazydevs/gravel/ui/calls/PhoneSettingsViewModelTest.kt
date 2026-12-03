package com.lazydevs.gravel.ui.calls

import com.lazydevs.gravel.settings.PhonePrefs
import com.lazydevs.gravel.settings.PhoneSettings
import com.lazydevs.gravel.testing.MainDispatcherRule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PhoneSettingsViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private class FakePhoneSettings : PhoneSettings {
        val flow = MutableStateFlow(PhonePrefs())
        override val prefs: Flow<PhonePrefs> = flow
        override fun update(change: (PhonePrefs) -> PhonePrefs) { flow.value = change(flow.value) }
    }

    @Test
    fun `edits apply to the stored prefs`() = runTest(main.dispatcher) {
        val settings = FakePhoneSettings()
        val vm = PhoneSettingsViewModel(settings)
        vm.prefs.launchIn(backgroundScope)
        vm.edit { it.copy(answerOnSpeaker = true) }
        vm.edit { it.copy(facesByLastUsed = true, musicSeek = false) }
        vm.edit { it.copy(appUpdatesWifiOnly = false) }
        assertTrue(vm.prefs.value.answerOnSpeaker)
        assertEquals(false, vm.prefs.value.appUpdatesWifiOnly)
        assertTrue(vm.prefs.value.preloadAppUpdates, "default kept")
        assertTrue(vm.prefs.value.facesByLastUsed)
        assertEquals(false, vm.prefs.value.musicSeek)
        assertEquals(false, vm.prefs.value.muteCallSoundsWhenConnected, "untouched")
    }
}
