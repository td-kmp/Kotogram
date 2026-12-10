package com.xbot.kotogram.feature.chats.impl.screen.list

internal sealed interface ChatListScreenAction {
    data object OnEditClick : ChatListScreenAction

    data object OnNewStoryClick : ChatListScreenAction

    data object OnComposeClick : ChatListScreenAction

    data class OnStoryClick(
        val chatId: Long,
    ) : ChatListScreenAction
}
