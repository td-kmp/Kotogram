package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateActiveLiveLocationMessages
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.toPersistentList

internal fun AccountState.reduceLiveLocations(action: Any): AccountState {
    val reduced = activeLiveLocationMessages.reduce(action)
    return if (reduced === activeLiveLocationMessages) this else copy(activeLiveLocationMessages = reduced)
}

private fun PersistentList<Message>.reduce(action: Any): PersistentList<Message> = when (action) {
    is UpdateActiveLiveLocationMessages -> action.let { it.messages.toPersistentList() }
    else -> this
}
