package com.xbot.kotogram.core.telegram.store

internal val ChatSearchReducer = reducer(AccountState::chatSearch, { copy(chatSearch = it) }) {
    on<ChatSearchAction.RecentlyFoundLoaded> { copy(recentlyFoundChatIds = it.chatIds) }
    on<ChatSearchAction.RecentlyFoundAdded> {
        copy(
            recentlyFoundChatIds =
                [it.chatId] + (recentlyFoundChatIds - it.chatId),
        )
    }
    on<ChatSearchAction.RecentlyFoundRemoved> { copy(recentlyFoundChatIds = recentlyFoundChatIds - it.chatId) }
    on<ChatSearchAction.RecentlyFoundCleared> { copy(recentlyFoundChatIds = []) }
    on<ChatSearchAction.TopChatsLoaded> { copy(topChatIds = topChatIds.putting(it.category, it.chatIds)) }
    on<ChatSearchAction.TopChatRemoved> { removed ->
        val ids = topChatIds[removed.category]
        if (ids == null) this else copy(topChatIds = topChatIds.putting(removed.category, ids - removed.chatId))
    }
    on<ChatSearchAction.SimilarChatsLoaded> { copy(similarChats = similarChats.putting(it.chatId, it.similar)) }
    on<ChatSearchAction.SimilarBotsLoaded> { copy(similarBots = similarBots.putting(it.botUserId, it.similar)) }
    on<ChatSearchAction.RecommendedLoaded> { copy(recommendedChatIds = it.chatIds) }
    on<ChatSearchAction.RecentInlineBotsLoaded> { copy(recentInlineBotIds = it.userIds) }
}
