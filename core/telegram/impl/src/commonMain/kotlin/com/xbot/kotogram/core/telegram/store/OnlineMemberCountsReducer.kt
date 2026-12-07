package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateChatOnlineMemberCount
import kotlinx.collections.immutable.PersistentMap

internal object OnlineMemberCountsReducer : SliceReducer<PersistentMap<Long, Int>>(
    AccountState::onlineMemberCounts,
    { state, counts -> state.copy(onlineMemberCounts = counts) },
) {
    override fun reduce(
        slice: PersistentMap<Long, Int>,
        update: Update,
    ): PersistentMap<Long, Int> = when (update) {
        is UpdateChatOnlineMemberCount -> slice.putting(update.chatId, update.onlineMemberCount)
        else -> slice
    }
}
