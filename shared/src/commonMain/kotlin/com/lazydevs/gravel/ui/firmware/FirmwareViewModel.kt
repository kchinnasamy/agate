package com.lazydevs.gravel.ui.firmware

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.firmware.FirmwareRepository
import com.lazydevs.gravel.firmware.FirmwareState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.io.files.Path

data class FirmwareUiState(
    val firmware: FirmwareState = FirmwareState(),
    /** A .pbz the user picked, awaiting confirmation. */
    val pending: Path? = null,
    /** The online update is awaiting confirmation. */
    val pendingUpdate: Boolean = false,
    val message: String? = null,
)

class FirmwareViewModel(private val repository: FirmwareRepository) : ViewModel() {

    private val pending = MutableStateFlow<Path?>(null)
    private val pendingUpdate = MutableStateFlow(false)
    private val message = MutableStateFlow<String?>(null)

    val state: StateFlow<FirmwareUiState> = combine(repository.state, pending, pendingUpdate, message) { fw, p, u, m ->
        FirmwareUiState(firmware = fw, pending = p, pendingUpdate = u, message = m)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FirmwareUiState())

    fun checkForUpdate() {
        viewModelScope.launch { repository.checkForUpdate() }
    }

    /** The user tapped Install on the online update; ask for confirmation first. */
    fun requestUpdate() { pendingUpdate.value = true }

    /** Offer a picked file for confirmation; anything that is not a .pbz is refused with a message. */
    fun offer(file: Path?, unreadable: String, notPbz: String) {
        message.value = when {
            file == null -> unreadable
            !file.name.endsWith(".pbz", ignoreCase = true) -> notPbz
            else -> { pending.value = file; return }
        }
    }

    /** Resolve the file in the view-model scope (the caller's effect may be cancelled meanwhile). */
    fun offerFrom(source: suspend () -> Path?, unreadable: String, notPbz: String) {
        viewModelScope.launch { offer(source(), unreadable, notPbz) }
    }

    fun cancel() { pending.value = null; pendingUpdate.value = false }

    /** The user confirmed the warning dialog, for either a picked file or the online update. */
    fun confirmInstall() {
        if (pendingUpdate.value) {
            pendingUpdate.value = false
            viewModelScope.launch { repository.installUpdate() }
            return
        }
        val file = pending.value ?: return
        pending.value = null
        viewModelScope.launch { repository.install(file) }
    }

    fun messageShown() { message.value = null }
}
