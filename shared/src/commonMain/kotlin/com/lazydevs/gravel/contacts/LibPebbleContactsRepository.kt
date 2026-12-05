package com.lazydevs.gravel.contacts

import androidx.paging.PagingSource
import io.rebble.libpebblecommon.connection.Contacts
import io.rebble.libpebblecommon.connection.Vibrations
import io.rebble.libpebblecommon.database.dao.ContactWithCount
import io.rebble.libpebblecommon.database.entity.MuteState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class LibPebbleContactsRepository(
    private val contacts: Contacts,
    vibrations: Vibrations,
    private val granted: () -> Boolean,
    override val isSupported: Boolean = true,
) : ContactsRepository {

    override val isGranted: Boolean get() = granted()

    override val vibePatterns: Flow<List<String>> = vibrations.vibePatterns().map { list -> list.map { it.name } }

    /** libpebble3 hands out a paging source; one generous page is plenty for a phone's contacts. */
    override suspend fun contacts(query: String, onlyNotified: Boolean): List<ContactRow> {
        val result = contacts.getContactsWithCounts(query.trim(), onlyNotified)
            .load(PagingSource.LoadParams.Refresh(key = null, loadSize = PAGE, placeholdersEnabled = false))
        val page = (result as? PagingSource.LoadResult.Page<Int, ContactWithCount>)?.data ?: return emptyList()
        return page.map { it.toRow() }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
    }

    override fun update(id: String, mute: ContactMute, vibePattern: String?) {
        val state = when (mute) {
            ContactMute.Normal -> MuteState.Never
            ContactMute.Muted -> MuteState.Always
            ContactMute.Priority -> MuteState.Exempt
        }
        contacts.updateContactState(id, state, vibePattern)
    }

    private fun ContactWithCount.toRow() = ContactRow(
        id = contact.lookupKey,
        name = contact.name,
        mute = when (contact.muteState) {
            MuteState.Always -> ContactMute.Muted
            MuteState.Exempt -> ContactMute.Priority
            else -> ContactMute.Normal
        },
        vibePattern = contact.vibePatternName,
        notificationCount = count,
    )

    private companion object {
        const val PAGE = 5000
    }
}
