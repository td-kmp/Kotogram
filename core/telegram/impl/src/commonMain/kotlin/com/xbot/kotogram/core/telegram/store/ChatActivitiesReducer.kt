package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.ChatActionCancel
import io.xbot.tdlib.api.UpdateChatAction
import kotlinx.collections.immutable.persistentListOf

// Adapted from TelegramCore's PeerInputActivityManager; TDLib ends each action itself with chatActionCancel.
internal val ChatActivitiesReducer = reducer(AccountState::chatActivities, { copy(chatActivities = it) }) {
    on<UpdateChatAction> { update ->
        val others = (this[update.chatId] ?: persistentListOf())
            .removingAll { it.senderId == update.senderId && it.topicId == update.topicId }
        val next = if (update.action is ChatActionCancel) {
            others
        } else {
            others.adding(ChatActivity(update.topicId, update.senderId, update.action))
        }
        if (next.isEmpty()) removing(update.chatId) else putting(update.chatId, next)
    }
}
