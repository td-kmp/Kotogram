package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateActiveLiveLocationMessages
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.toPersistentList

internal object LiveLocationsReducer : SliceReducer<PersistentList<Message>>(
    AccountState::activeLiveLocationMessages,
    { state, messages -> state.copy(activeLiveLocationMessages = messages) },
) {
    override fun reduce(
        slice: PersistentList<Message>,
        update: Update,
    ): PersistentList<Message> = when (update) {
        is UpdateActiveLiveLocationMessages -> update.messages.toPersistentList()
        else -> slice
    }
}
