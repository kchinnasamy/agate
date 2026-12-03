package com.lazydevs.gravel.ui.notificationapps

import com.lazydevs.gravel.testing.FakeNotificationSettings
import com.lazydevs.gravel.testing.MainDispatcherRule
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NotificationOptionsViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @Test
    fun `switches write through to the settings`() = runTest(main.dispatcher) {
        val settings = FakeNotificationSettings()
        val vm = NotificationOptionsViewModel(settings)
        vm.prefs.launchIn(backgroundScope)
        vm.setMuteSounds(true)
        vm.setSendImages(false)
        vm.setAndroidVibePatterns(true)
        vm.setNewAppsEnabled(false)
        vm.setHideContentInLogs(false)
        assertFalse(vm.prefs.value.hideContentInLogs)
        assertTrue(vm.prefs.value.muteSoundsWhenConnected)
        assertFalse(vm.prefs.value.sendImages)
        assertTrue(vm.prefs.value.androidVibePatterns)
        assertFalse(vm.prefs.value.newAppsEnabled)
        assertEquals(listOf("mutesounds:true", "images:false", "androidvibes:true", "newapps:false", "hidelogs:false"), settings.calls)
    }
}
