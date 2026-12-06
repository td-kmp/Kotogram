package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateChatOnlineMemberCount

internal object OnlineMemberCountsReducer {
    fun reduce(
        state: AccountState,
        update: Update,
    ): AccountState = if (update is UpdateChatOnlineMemberCount) {
        state.copy(onlineMemberCounts = state.onlineMemberCounts.putting(update.chatId, update.onlineMemberCount))
    } else {
        state
    }
}
