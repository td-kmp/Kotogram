package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.extensions.adding
import com.xbot.kotogram.core.telegram.extensions.leaving
import com.xbot.kotogram.core.telegram.extensions.removing
import com.xbot.kotogram.core.telegram.extensions.withBlockList
import io.xbot.tdlib.api.BlockList
import io.xbot.tdlib.api.ChatTypePrivate
import io.xbot.tdlib.api.ChatTypeSecret
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.MessageSenderChat
import io.xbot.tdlib.api.MessageSenderUser
import io.xbot.tdlib.api.StoryInteractions
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateChatBlockList
import io.xbot.tdlib.api.UpdateUserFullInfo
import kotlinx.collections.immutable.PersistentMap

internal object BlockListsReducer : AccountReducer {
    override fun reduce(
        state: AccountState,
        update: Update,
    ): AccountState = when (update) {
        is UpdateChatBlockList -> {
            val chat = state.peers.chats[update.chatId]
            val sender = when (val type = chat?.type) {
                null, is ChatTypeSecret -> null
                is ChatTypePrivate -> MessageSenderUser(userId = type.userId)
                else -> MessageSenderChat(chatId = update.chatId)
            }
            if (sender == null) state else changing(state, sender, chat?.blockList, update.blockList)
        }

        is UpdateUserFullInfo -> {
            val known = state.peers.userFullInfos[update.userId]
            if (known == null || update.userId in state.peers.chats) {
                state
            } else {
                changing(
                    state,
                    MessageSenderUser(userId = update.userId),
                    known.blockList,
                    update.userFullInfo.blockList,
                )
            }
        }

        else -> state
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
        return state.copy(
            peerLists = state.peerLists.copy(blockedMessageSenders = lists),
        ).withInteractions(sender, blockList)
    }

    // Adapted from TelegramCore's BlockedPeersContext: a sender moves between lists, counted even past the loaded pages.
    private fun changing(
        state: AccountState,
        sender: MessageSender,
        was: BlockList?,
        now: BlockList?,
    ): AccountState {
        if (was == now) return state
        var lists = state.peerLists.blockedMessageSenders
        for ((key, value) in state.peerLists.blockedMessageSenders) {
            val list = when (key) {
                now -> value.adding(sender) { it }
                was -> value.leaving(sender)
                else -> value
            }
            lists = lists.putting(key, list)
        }
        return state.copy(peerLists = state.peerLists.copy(blockedMessageSenders = lists)).withInteractions(sender, now)
    }

    // Adapted from TelegramCore's isBlockedFromStories on peers: a story's viewer shows the sender's block list.
    private fun AccountState.withInteractions(
        sender: MessageSender,
        blockList: BlockList?,
    ): AccountState {
        val interactions = storyInteractions
        val own = interactions.own.withBlockList(sender, blockList)
        val chats = interactions.chats.withBlockList(sender, blockList)
        return if (own === interactions.own && chats === interactions.chats) {
            this
        } else {
            copy(storyInteractions = interactions.copy(own = own, chats = chats))
        }
    }

    private fun <K> PersistentMap<K, StoryInteractions>.withBlockList(
        sender: MessageSender,
        blockList: BlockList?,
    ): PersistentMap<K, StoryInteractions> = entries.fold(this) { all, entry ->
        val changed = entry.value.withBlockList(sender, blockList)
        if (changed === entry.value) all else all.putting(entry.key, changed)
    }
}
