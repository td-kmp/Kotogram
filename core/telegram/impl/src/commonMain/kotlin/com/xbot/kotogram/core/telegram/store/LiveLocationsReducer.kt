package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateActiveLiveLocationMessages
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.toPersistentList

internal fun AccountState.reduceLiveLocations(update: Update): AccountState {
    val reduced = activeLiveLocationMessages.reduce(update)
    return if (reduced === activeLiveLocationMessages) this else copy(activeLiveLocationMessages = reduced)
}

private fun PersistentList<Message>.reduce(update: Update): PersistentList<Message> = when (update) {
    is UpdateActiveLiveLocationMessages -> update.let { it.messages.toPersistentList() }
    else -> this
}
