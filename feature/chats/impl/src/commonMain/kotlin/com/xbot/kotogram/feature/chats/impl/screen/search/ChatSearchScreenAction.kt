package com.xbot.kotogram.feature.chats.impl.screen.search

internal sealed interface ChatSearchScreenAction {
    data class OnChatOpen(
        val chatId: Long,
    ) : ChatSearchScreenAction
}
