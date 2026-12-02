package com.lazydevs.gravel.ui.notificationapps

import com.lazydevs.gravel.notifications.MuteRule
import com.lazydevs.gravel.notifications.NotificationPrefs
import com.lazydevs.gravel.notifications.RuleField
import com.lazydevs.gravel.testing.FakeNotificationSettings
import com.lazydevs.gravel.testing.MainDispatcherRule
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals

class QuickRepliesAndRulesTest {
    @get:Rule val main = MainDispatcherRule()
    private val settings = FakeNotificationSettings()

    @Test
    fun `quick replies are added, edited and removed without blanks`() = runTest(main.dispatcher) {
        settings.prefsFlow.value = NotificationPrefs(quickReplies = listOf("Ok", "Yes"))
        val vm = QuickRepliesViewModel(settings)
        vm.replies.launchIn(backgroundScope)
        vm.add("  Call me ")
        assertEquals(listOf("Ok", "Yes", "Call me"), vm.replies.value)
        vm.replace(1, "No")
        assertEquals(listOf("Ok", "No", "Call me"), vm.replies.value)
        vm.remove(0)
        assertEquals(listOf("No", "Call me"), vm.replies.value)
        vm.add("   ")
        assertEquals(listOf("No", "Call me"), vm.replies.value, "blank entries are ignored")
    }

    @Test
    fun `app detail exposes and edits mute rules`() = runTest(main.dispatcher) {
        val vm = AppDetailViewModel("com.example.chat", settings)
        vm.state.launchIn(backgroundScope)
        vm.addRule(MuteRule(pattern = "is typing", field = RuleField.Body))
        assertEquals(listOf("is typing"), vm.state.value.rules.map { it.pattern })
        assertEquals(RuleField.Body, vm.state.value.rules.single().field)
        vm.deleteRule(vm.state.value.rules.single())
        assertEquals(emptyList(), vm.state.value.rules)
        assertEquals(listOf("rule+:com.example.chat:is typing", "rule-:com.example.chat:1"), settings.calls)
    }
}
