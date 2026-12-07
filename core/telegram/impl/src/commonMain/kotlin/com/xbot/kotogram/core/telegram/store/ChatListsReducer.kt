package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.ChatPosition
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateChatDraftMessage
import io.xbot.tdlib.api.UpdateChatFolders
import io.xbot.tdlib.api.UpdateChatLastMessage
import io.xbot.tdlib.api.UpdateChatPosition
import io.xbot.tdlib.api.UpdateNewChat
import io.xbot.tdlib.api.UpdateUnreadChatCount
import io.xbot.tdlib.api.UpdateUnreadMessageCount

internal object ChatListsReducer : AccountReducer {
    override fun reduce(
        state: AccountState,
        update: Update,
    ): AccountState {
        val lists = state.chatLists
        return when (update) {
            is UpdateNewChat -> state.placing(update.chat.id, old = [], new = update.chat.positions)

            is UpdateChatPosition -> state.placing(update.chatId, update.position)

            is UpdateChatLastMessage -> state.placing(update.chatId, state.positionsOf(update.chatId), update.positions)

            is UpdateChatDraftMessage -> state.placing(
                update.chatId,
                state.positionsOf(update.chatId),
                update.positions,
            )

            is UpdateChatFolders -> state.copy(chatLists = lists.copy(folders = update))

            is UpdateUnreadChatCount -> state.copy(
                chatLists = lists.copy(unreadChatCounts = lists.unreadChatCounts.putting(update.chatList, update)),
            )

            is UpdateUnreadMessageCount -> state.copy(
                chatLists = lists.copy(
                    unreadMessageCounts = lists.unreadMessageCounts.putting(update.chatList, update),
                ),
            )

            else -> state
        }
    }

    private fun AccountState.positionsOf(chatId: Long): List<ChatPosition> = peers.chats[chatId]?.positions.orEmpty()

    private fun AccountState.placing(
        chatId: Long,
        old: List<ChatPosition>,
        new: List<ChatPosition>,
    ): AccountState {
        val left = old.filter { position -> new.none { it.list == position.list } }.map { it.copy(order = 0L) }
        return (left + new).fold(this) { state, position -> state.placing(chatId, position) }
    }

    private fun AccountState.placing(
        chatId: Long,
        position: ChatPosition,
    ): AccountState {
        val orders = chatLists.orders
        val order = (orders[position.list] ?: ChatListOrder()).placing(chatId, position.order)
        return copy(chatLists = chatLists.copy(orders = orders.putting(position.list, order)))
    }
}
