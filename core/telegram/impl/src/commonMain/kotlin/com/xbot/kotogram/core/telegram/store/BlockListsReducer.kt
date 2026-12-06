package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.extensions.adding
import com.xbot.kotogram.core.telegram.extensions.removing
import io.xbot.tdlib.api.BlockList
import io.xbot.tdlib.api.ChatTypePrivate
import io.xbot.tdlib.api.ChatTypeSecret
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.MessageSenderChat
import io.xbot.tdlib.api.MessageSenderUser
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateChatBlockList

internal object BlockListsReducer {
    fun reduce(
        state: AccountState,
        update: Update,
    ): AccountState {
        if (update !is UpdateChatBlockList) return state
        val sender = when (val type = state.peers.chats[update.chatId]?.type) {
            null, is ChatTypeSecret -> null
            is ChatTypePrivate -> MessageSenderUser(userId = type.userId)
            else -> MessageSenderChat(chatId = update.chatId)
        }
        return if (sender == null) state else withSender(state, sender, update.blockList)
    }

    fun withSender(
        state: AccountState,
        sender: MessageSender,
        blockList: BlockList?,
    ): AccountState {
        var lists = state.peerLists.blockedMessageSenders
        for ((key, value) in state.peerLists.blockedMessageSenders) {
            val list = if (key == blockList) value.adding(sender) { it } else value.removing { it == sender }
            lists = lists.putting(key, list)
        }
        return state.copy(peerLists = state.peerLists.copy(blockedMessageSenders = lists))
    }
}
