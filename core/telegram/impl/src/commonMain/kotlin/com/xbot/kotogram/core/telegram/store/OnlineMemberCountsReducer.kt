package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateChatOnlineMemberCount
import kotlinx.collections.immutable.PersistentMap

internal fun AccountState.reduceOnlineMemberCounts(action: Any): AccountState {
    val reduced = onlineMemberCounts.reduce(action)
    return if (reduced === onlineMemberCounts) this else copy(onlineMemberCounts = reduced)
}

private fun PersistentMap<Long, Int>.reduce(action: Any): PersistentMap<Long, Int> = when (action) {
    is UpdateChatOnlineMemberCount -> action.let { putting(it.chatId, it.onlineMemberCount) }
    else -> this
}
