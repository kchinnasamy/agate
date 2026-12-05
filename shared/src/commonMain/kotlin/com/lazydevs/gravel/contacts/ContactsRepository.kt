package com.lazydevs.gravel.contacts

import kotlinx.coroutines.flow.Flow

/** [Priority] contacts get through even when their app or channel is muted. */
enum class ContactMute { Normal, Muted, Priority }

data class ContactRow(
    val id: String,
    val name: String,
    val mute: ContactMute = ContactMute.Normal,
    /** Custom vibration pattern name, or null for the app's default. */
    val vibePattern: String? = null,
    val notificationCount: Int = 0,
)

/** The phone's contacts as libpebble3 knows them, free of library types. */
interface ContactsRepository {
    /** Whether the contacts permission has been granted (it comes with the Calls access). */
    val isGranted: Boolean

    /** False where per-contact settings have no source (iOS: no contacts access); the rows are hidden. */
    val isSupported: Boolean get() = true
    val vibePatterns: Flow<List<String>>
    suspend fun contacts(query: String, onlyNotified: Boolean): List<ContactRow>
    fun update(id: String, mute: ContactMute, vibePattern: String?)
}
