package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.ChatActionCancel
import io.xbot.tdlib.api.UpdateChatAction
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentListOf

// Adapted from TelegramCore's PeerInputActivityManager; TDLib ends each action itself with chatActionCancel.
internal fun AccountState.reduceChatActivities(action: Any): AccountState {
    val reduced = chatActivities.reduce(action)
    return if (reduced === chatActivities) this else copy(chatActivities = reduced)
}

private fun PersistentMap<Long, PersistentList<ChatActivity>>.reduce(
    action: Any,
): PersistentMap<Long, PersistentList<ChatActivity>> = when (action) {
    is UpdateChatAction -> action.let { update ->
        val others = (this[update.chatId] ?: persistentListOf())
            .removingAll { it.senderId == update.senderId && it.topicId == update.topicId }
        val next = if (update.action is ChatActionCancel) {
            others
        } else {
            others.adding(ChatActivity(update.topicId, update.senderId, update.action))
        }
        if (next.isEmpty()) removing(update.chatId) else putting(update.chatId, next)
    }

    else -> this
}
