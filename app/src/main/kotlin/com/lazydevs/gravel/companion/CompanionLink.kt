package com.lazydevs.gravel.companion

import android.content.IntentSender

/**
 * Android's Companion Device Manager association for the watch. Holding one lets Gravel start
 * foreground services from the background (the microphone service for dictation after a reboot
 * or update) and request notification access with an in-app dialog.
 */
interface CompanionLink {
    val isLinked: Boolean

    /**
     * Prepares the one-time system consent dialog. Returns the sender the UI must launch, or null
     * when already linked or the platform cannot offer the dialog (then the caller carries on
     * without a link).
     */
    suspend fun requestLink(): IntentSender?
}
