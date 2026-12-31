package com.lazydevs.agate.ui.apps

import org.jetbrains.compose.resources.getString
import com.lazydevs.agate.res.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.agate.apps.AppPermission
import com.lazydevs.agate.apps.AppVersions
import com.lazydevs.agate.store.StoreApp
import com.lazydevs.agate.store.StoreRepository
import com.lazydevs.agate.apps.InstallResult
import com.lazydevs.agate.apps.LockerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.io.files.Path

class AppsViewModel(
    private val repository: LockerRepository,
    private val strings: Strings,
    private val store: StoreRepository? = null,
) : ViewModel() {

    /** Host-provided texts so this stays free of Android resources (and testable). */
    data class Strings(
        val installed: suspend (String) -> String,
        val installFailed: suspend (String) -> String,
        val removed: suspend (String) -> String,
        val removeFailed: suspend (String) -> String,
        val unreadable: suspend () -> String,
    ) {
        companion object {
            /** The app's own translated messages. */
            val Default = Strings(
                installed = { getString(Res.string.apps_installed, it) },
                installFailed = { getString(Res.string.apps_install_failed, it) },
                removed = { getString(Res.string.apps_removed, it) },
                removeFailed = { getString(Res.string.apps_remove_failed, it) },
                unreadable = { getString(Res.string.apps_unreadable) },
            )
        }
    }

    private val installing = MutableStateFlow<String?>(null)
    private val message = MutableStateFlow<String?>(null)
    private val review = MutableStateFlow<PendingInstall?>(null)
    private val updates = MutableStateFlow(UpdateState())

    val state: StateFlow<AppsState> = combine(
        combine(repository.apps, installing, message, review, updates) { apps, inst, msg, rev, upd ->
            AppsState(loading = false, apps = apps, installing = inst, message = msg, review = rev, updates = upd)
        },
        repository.permissionRequests,
    ) { state, requests -> state.copy(permissionRequests = requests) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppsState())

    /** Asks the store about every non-system app; the result lands in [AppsState.updates]. */
    fun checkForUpdates() {
        val store = store ?: return
        if (updates.value.checking) return
        viewModelScope.launch {
            updates.value = updates.value.copy(checking = true)
            val found = mutableMapOf<String, StoreApp>()
            for (app in state.value.apps.filter { !it.system }) {
                val latest = runCatching { store.appByUuid(app.id) }.getOrNull() ?: continue
                if (AppVersions.isNewer(latest.version, app.version)) found[app.id] = latest
            }
            updates.value = UpdateState(checking = false, checked = true, available = found)
        }
    }

    /** Installs the store's newer release over the current one. */
    fun update(id: String) {
        val store = store ?: return
        val latest = updates.value.available[id] ?: return
        viewModelScope.launch {
            installing.value = latest.title
            message.value = when (val r = store.install(latest)) {
                InstallResult.Installed -> { updates.value = updates.value.copy(available = updates.value.available - id); strings.installed(latest.title) }
                is InstallResult.Failed -> strings.installFailed(r.reason)
            }
            installing.value = null
        }
    }

    fun install(pbw: Path) = installFrom { pbw }

    /**
     * Resolve the file (e.g. copy a content URI into the cache) and install it. Runs in the
     * view-model scope so it survives the UI consuming the pending intent that triggered it.
     */
    fun installFrom(source: suspend () -> Path?) {
        viewModelScope.launch {
            installing.value = "…"
            val pbw = source()
            if (pbw == null) {
                message.value = strings.unreadable()
                installing.value = null
                return@launch
            }
            val asks = repository.review(pbw)
            if (asks.isNotEmpty()) {
                // Hold the install until the user has answered the permission questions.
                installing.value = null
                review.value = PendingInstall(pbw, asks)
                return@launch
            }
            doInstall(pbw, emptyMap())
        }
    }

    /** The user answered the permission dialog; a denied required permission still installs, libpebble3 decides what the app may do. */
    fun confirmReview(granted: Map<String, Boolean>) {
        val pending = review.value ?: return
        review.value = null
        viewModelScope.launch { doInstall(pending.file, granted) }
    }

    fun cancelReview() { review.value = null }

    /** Answers every permission [appId] is waiting on. */
    fun answerPermissions(appId: String, allow: Boolean) {
        val request = state.value.permissionRequests.firstOrNull { it.appId == appId } ?: return
        viewModelScope.launch { repository.decidePermissions(appId, request.asks.associate { it.key to allow }) }
    }

    /** Every permission [id] declared or has used, with the user's answers. */
    fun permissions(id: String): Flow<List<AppPermission>?> = repository.permissions(id)

    /** Allows or denies one of [id]'s permissions, answered or not. */
    fun setPermission(id: String, key: String, allow: Boolean) {
        viewModelScope.launch { repository.decidePermissions(id, mapOf(key to allow)) }
    }

    private suspend fun doInstall(pbw: Path, granted: Map<String, Boolean>) {
        installing.value = pbw.name
        message.value = when (val r = repository.install(pbw, granted)) {
            InstallResult.Installed -> strings.installed(pbw.name)
            is InstallResult.Failed -> strings.installFailed(r.reason)
        }
        installing.value = null
    }

    /** Swaps the app with its neighbour of the same kind; [delta] is -1 for up, +1 for down. */
    fun move(id: String, delta: Int) {
        val app = state.value.apps.firstOrNull { it.id == id } ?: return
        val siblings = state.value.apps.filter { it.kind == app.kind }.sortedBy { it.order }
        val index = siblings.indexOfFirst { it.id == id }
        val target = siblings.getOrNull(index + delta) ?: return
        viewModelScope.launch { repository.setOrder(id, target.order) }
    }

    fun launch(id: String) {
        viewModelScope.launch { repository.launch(id) }
    }

    fun remove(id: String, title: String) {
        viewModelScope.launch {
            message.value = if (repository.remove(id)) strings.removed(title) else strings.removeFailed(title)
        }
    }

    fun messageShown() {
        message.value = null
    }
}
