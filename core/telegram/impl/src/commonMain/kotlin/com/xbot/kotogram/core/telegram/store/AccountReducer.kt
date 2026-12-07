package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update

internal fun interface AccountReducer {
    fun reduce(
        state: AccountState,
        update: Update,
    ): AccountState
}
