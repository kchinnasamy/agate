package com.lazydevs.agate.ui.apps

import com.lazydevs.agate.apps.LockerAppKind
import com.lazydevs.agate.apps.LockerAppRow
import com.lazydevs.agate.apps.PermissionAsk
import com.lazydevs.agate.testing.FakeLockerRepository
import com.lazydevs.agate.testing.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class AppsReorderAndReviewTest {
    @get:Rule val main = MainDispatcherRule()
    private val repo = FakeLockerRepository()
    private val strings = AppsViewModel.Strings({ "ok $it" }, { "fail $it" }, { "gone $it" }, { "stuck $it" }, { "unreadable" })

    private fun face(id: String, order: Int) = LockerAppRow(id, id, "dev", null, LockerAppKind.Watchface, sideloaded = false, system = false, order = order)

    @Test
    fun `lists follow the watch order and moves swap with the neighbour`() = runTest(main.dispatcher) {
        val vm = AppsViewModel(repo, strings)
        vm.state.launchIn(backgroundScope)
        repo.appsFlow.value = listOf(face("b", 1), face("a", 0), face("c", 2), LockerAppRow("x", "x", "", null, LockerAppKind.Watchapp, false, false, order = 0))
        assertEquals(listOf("a", "b", "c"), vm.state.value.watchfaces.map { it.id })
        vm.move("c", -1)
        assertEquals(listOf("order:c:1"), repo.calls)
        vm.move("a", -1)
        assertEquals(1, repo.calls.size, "top item cannot move up")
        vm.move("a", 1)
        assertEquals("order:a:1", repo.calls.last())
    }

    @Test
    fun `sideload with permissions waits for the review answer`() = runTest(main.dispatcher) {
        repo.reviewResult = listOf(PermissionAsk("Location", "for weather", required = false, preGranted = false), PermissionAsk("Internet", null, required = true, preGranted = true))
        val vm = AppsViewModel(repo, strings)
        vm.state.launchIn(backgroundScope)
        vm.install(kotlinx.io.files.Path("face.pbw"))
        val pending = assertNotNull(vm.state.value.review)
        assertEquals(listOf("Location", "Internet"), pending.asks.map { it.key })
        assertEquals(emptyList(), repo.calls, "nothing installed yet")
        vm.confirmReview(mapOf("Location" to false, "Internet" to true))
        assertNull(vm.state.value.review)
        assertEquals(listOf("install:face.pbw:Internet=true,Location=false"), repo.calls)
        assertEquals("ok face.pbw", vm.state.value.message)
    }

    @Test
    fun `cancelling the review installs nothing`() = runTest(main.dispatcher) {
        repo.reviewResult = listOf(PermissionAsk("Health", null, required = false, preGranted = false))
        val vm = AppsViewModel(repo, strings)
        vm.state.launchIn(backgroundScope)
        vm.install(kotlinx.io.files.Path("face.pbw"))
        vm.cancelReview()
        assertNull(vm.state.value.review)
        assertEquals(emptyList(), repo.calls)
        assertNull(vm.state.value.installing)
    }

    @Test
    fun `apps waiting on permissions show, and one answer covers all they asked for`() = runTest(main.dispatcher) {
        val vm = AppsViewModel(repo, strings)
        vm.state.launchIn(backgroundScope)
        val asks = listOf(PermissionAsk("Calendar", "Events", required = false, preGranted = false), PermissionAsk("Location", null, required = false, preGranted = false))
        repo.requests.value = listOf(com.lazydevs.agate.apps.PermissionRequest("g1", "Gridlock", asks))
        assertEquals(listOf("Gridlock"), vm.state.value.permissionRequests.map { it.title })

        vm.answerPermissions("g1", allow = true)
        vm.answerPermissions("g1", allow = false)
        vm.answerPermissions("unknown", allow = true)
        assertEquals(listOf("decide:g1:{Calendar=true, Location=true}", "decide:g1:{Calendar=false, Location=false}"), repo.calls)
    }

    @Test
    fun `an app's permissions come from the repository, and one switch saves only that permission`() = runTest(main.dispatcher) {
        val vm = AppsViewModel(repo, strings)
        val timeline = com.lazydevs.agate.apps.AppPermission("Timeline", null, required = false, com.lazydevs.agate.apps.PermissionState.Denied)
        repo.permissions.value = listOf(timeline)
        assertEquals(listOf(timeline), vm.permissions("w1").first())

        vm.setPermission("w1", "Timeline", allow = true)
        assertEquals(listOf("decide:w1:{Timeline=true}"), repo.calls)
    }
}
