package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateChatOnlineMemberCount
import kotlinx.collections.immutable.PersistentMap

internal fun AccountState.reduceOnlineMemberCounts(update: Update): AccountState {
    val reduced = onlineMemberCounts.reduce(update)
    return if (reduced === onlineMemberCounts) this else copy(onlineMemberCounts = reduced)
}

private fun PersistentMap<Long, Int>.reduce(update: Update): PersistentMap<Long, Int> = when (update) {
    is UpdateChatOnlineMemberCount -> update.let { putting(it.chatId, it.onlineMemberCount) }
    else -> this
}
