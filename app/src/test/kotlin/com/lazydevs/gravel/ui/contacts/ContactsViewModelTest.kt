package com.lazydevs.gravel.ui.contacts

import com.lazydevs.gravel.contacts.ContactMute
import com.lazydevs.gravel.contacts.ContactRow
import com.lazydevs.gravel.testing.FakeContactsRepository
import com.lazydevs.gravel.testing.MainDispatcherRule
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class ContactsViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val repo = FakeContactsRepository().apply {
        all = listOf(ContactRow("a", "Ada", notificationCount = 3), ContactRow("b", "Bob"), ContactRow("c", "Cleo", mute = ContactMute.Muted))
    }

    @Test
    fun `loads, searches and filters`() = runTest(main.dispatcher) {
        val vm = ContactsViewModel(repo)
        vm.state.launchIn(backgroundScope)
        advanceTimeBy(500)
        assertEquals(listOf("Ada", "Bob", "Cleo"), vm.state.value.contacts.map { it.name })
        assertFalse(vm.state.value.loading)
        vm.setQuery("bo")
        advanceTimeBy(500)
        assertEquals(listOf("Bob"), vm.state.value.contacts.map { it.name })
        vm.setQuery("")
        vm.setOnlyNotified(true)
        advanceTimeBy(500)
        assertEquals(listOf("Ada"), vm.state.value.contacts.map { it.name })
    }

    @Test
    fun `update writes through and reloads`() = runTest(main.dispatcher) {
        val vm = ContactsViewModel(repo)
        vm.state.launchIn(backgroundScope)
        advanceTimeBy(500)
        vm.update("b", ContactMute.Priority, "Double")
        assertEquals(listOf("contact:b:Priority:Double"), repo.calls)
        assertEquals(ContactMute.Priority, vm.state.value.contacts.first { it.id == "b" }.mute)
        advanceTimeBy(500)
        assertEquals("Double", vm.state.value.contacts.first { it.id == "b" }.vibePattern)
    }

    @Test
    fun `without permission nothing is loaded`() = runTest(main.dispatcher) {
        repo.granted = false
        val vm = ContactsViewModel(repo)
        vm.state.launchIn(backgroundScope)
        advanceTimeBy(500)
        assertFalse(vm.state.value.granted)
        assertEquals(0, repo.loads)
    }
}
