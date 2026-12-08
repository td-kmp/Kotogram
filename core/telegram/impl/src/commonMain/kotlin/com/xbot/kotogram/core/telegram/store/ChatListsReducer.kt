package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.ChatPosition
import io.xbot.tdlib.api.UpdateChatDraftMessage
import io.xbot.tdlib.api.UpdateChatFolders
import io.xbot.tdlib.api.UpdateChatLastMessage
import io.xbot.tdlib.api.UpdateChatPosition
import io.xbot.tdlib.api.UpdateNewChat
import io.xbot.tdlib.api.UpdateUnreadChatCount
import io.xbot.tdlib.api.UpdateUnreadMessageCount

internal fun AccountState.reduceChatLists(action: Any): AccountState {
    val reduced = chatLists.reduce(action)
    return if (reduced === chatLists) this else copy(chatLists = reduced)
}

private fun ChatListsState.reduce(action: Any): ChatListsState = when (action) {
    is UpdateNewChat -> action.let { placing(it.chat.id, it.chat.positions) }

    is UpdateChatPosition -> action.let { placing(it.chatId, it.position) }

    is UpdateChatLastMessage -> action.let { placing(it.chatId, it.positions) }

    is UpdateChatDraftMessage -> action.let { placing(it.chatId, it.positions) }

    is UpdateChatFolders -> action.let { copy(folders = it) }

    is UpdateUnreadChatCount -> action.let { copy(unreadChatCounts = unreadChatCounts.putting(it.chatList, it)) }

    is UpdateUnreadMessageCount -> action.let {
        copy(unreadMessageCounts = unreadMessageCounts.putting(it.chatList, it))
    }

    else -> this
}

// Adapted from TDLib's updateChatLastMessage: positions it doesn't list any more are lists the chat left.
private fun ChatListsState.placing(
    chatId: Long,
    positions: List<ChatPosition>,
): ChatListsState {
    val left = orders.filter { entry -> chatId in entry.value && positions.none { it.list == entry.key } }
        .map { ChatPosition(list = it.key, order = 0L) }
    return (left + positions).fold(this) { lists, position -> lists.placing(chatId, position) }
}

private fun ChatListsState.placing(
    chatId: Long,
    position: ChatPosition,
): ChatListsState {
    val order = (orders[position.list] ?: ChatListOrder()).placing(chatId, position.order)
    return copy(orders = orders.putting(position.list, order))
}
