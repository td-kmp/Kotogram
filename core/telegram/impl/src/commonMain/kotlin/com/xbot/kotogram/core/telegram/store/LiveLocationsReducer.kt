package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateActiveLiveLocationMessages
import kotlinx.collections.immutable.toPersistentList

internal object LiveLocationsReducer {
    fun reduce(
        state: AccountState,
        update: Update,
    ): AccountState = if (update is UpdateActiveLiveLocationMessages) {
        state.copy(activeLiveLocationMessages = update.messages.toPersistentList())
    } else {
        state
    }
}
