package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateChatOnlineMemberCount
import kotlinx.collections.immutable.PersistentMap

internal val OnlineMemberCountsReducer = reducer(AccountState::onlineMemberCounts, { copy(onlineMemberCounts = it) }) {
    on<UpdateChatOnlineMemberCount> { putting(it.chatId, it.onlineMemberCount) }
}
