package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Message
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateActiveLiveLocationMessages
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.toPersistentList

internal val LiveLocationsReducer =
    reducer(AccountState::activeLiveLocationMessages, { copy(activeLiveLocationMessages = it) }) {
        on<UpdateActiveLiveLocationMessages> { it.messages.toPersistentList() }
    }
