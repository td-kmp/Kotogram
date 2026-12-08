package com.xbot.kotogram.core.telegram.store

internal fun AccountState.reduceChatSearch(action: Any): AccountState {
    val reduced = chatSearch.reduce(action)
    return if (reduced === chatSearch) this else copy(chatSearch = reduced)
}

private fun ChatSearchState.reduce(action: Any): ChatSearchState = when (action) {
    is ChatSearchAction.RecentlyFoundLoaded -> action.let { copy(recentlyFoundChatIds = it.chatIds) }

    is ChatSearchAction.RecentlyFoundAdded -> action.let {
        copy(
            recentlyFoundChatIds =
                [it.chatId] + (recentlyFoundChatIds - it.chatId),
        )
    }

    is ChatSearchAction.RecentlyFoundRemoved -> action.let {
        copy(
            recentlyFoundChatIds =
                recentlyFoundChatIds - it.chatId,
        )
    }

    is ChatSearchAction.RecentlyFoundCleared -> action.let { copy(recentlyFoundChatIds = []) }

    is ChatSearchAction.TopChatsLoaded -> action.let { copy(topChatIds = topChatIds.putting(it.category, it.chatIds)) }

    is ChatSearchAction.TopChatRemoved -> action.let { removed ->
        val ids = topChatIds[removed.category]
        if (ids == null) this else copy(topChatIds = topChatIds.putting(removed.category, ids - removed.chatId))
    }

    is ChatSearchAction.SimilarChatsLoaded -> action.let {
        copy(similarChats = similarChats.putting(it.chatId, it.similar))
    }

    is ChatSearchAction.SimilarBotsLoaded -> action.let {
        copy(similarBots = similarBots.putting(it.botUserId, it.similar))
    }

    is ChatSearchAction.RecommendedLoaded -> action.let { copy(recommendedChatIds = it.chatIds) }

    is ChatSearchAction.RecentInlineBotsLoaded -> action.let { copy(recentInlineBotIds = it.userIds) }

    else -> this
}
