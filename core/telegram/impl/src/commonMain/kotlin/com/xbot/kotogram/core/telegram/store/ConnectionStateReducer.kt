package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.UpdateConnectionState

internal val ConnectionStateReducer = reducer(AccountState::connectionState, { copy(connectionState = it) }) {
    on<UpdateConnectionState> { it.state }
}
