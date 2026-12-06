package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.ChatActionCancel
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateChatAction
import kotlinx.collections.immutable.persistentListOf

// Adapted from TelegramCore's PeerInputActivityManager; TDLib ends each action itself with chatActionCancel.
internal object ChatActivitiesReducer {
    fun reduce(
        state: AccountState,
        update: Update,
    ): AccountState {
        if (update !is UpdateChatAction) return state
        val current = state.chatActivities[update.chatId] ?: persistentListOf()
        val others = current.removingAll { it.senderId == update.senderId && it.topicId == update.topicId }
        val next = if (update.action is ChatActionCancel) {
            others
        } else {
            others.adding(ChatActivity(update.topicId, update.senderId, update.action))
        }
        val activities = if (next.isEmpty()) {
            state.chatActivities.removing(update.chatId)
        } else {
            state.chatActivities.putting(update.chatId, next)
        }
        return state.copy(chatActivities = activities)
    }
}
