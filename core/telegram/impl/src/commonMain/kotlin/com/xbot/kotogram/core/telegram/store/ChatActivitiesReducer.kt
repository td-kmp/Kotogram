package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.ChatActionCancel
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateChatAction
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentListOf

// Adapted from TelegramCore's PeerInputActivityManager; TDLib ends each action itself with chatActionCancel.
internal object ChatActivitiesReducer : SliceReducer<PersistentMap<Long, PersistentList<ChatActivity>>>(
    AccountState::chatActivities,
    { state, activities -> state.copy(chatActivities = activities) },
) {
    override fun reduce(
        slice: PersistentMap<Long, PersistentList<ChatActivity>>,
        update: Update,
    ): PersistentMap<Long, PersistentList<ChatActivity>> {
        if (update !is UpdateChatAction) return slice
        val current = slice[update.chatId] ?: persistentListOf()
        val others = current.removingAll { it.senderId == update.senderId && it.topicId == update.topicId }
        val next = if (update.action is ChatActionCancel) {
            others
        } else {
            others.adding(ChatActivity(update.topicId, update.senderId, update.action))
        }
        return if (next.isEmpty()) slice.removing(update.chatId) else slice.putting(update.chatId, next)
    }
}
