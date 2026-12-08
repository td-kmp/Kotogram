package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.LoadedList
import io.xbot.tdlib.api.TopChatCategory

internal sealed interface ChatSearchAction : AccountAction {
    data class RecentlyFoundLoaded(
        val chatIds: List<Long>,
    ) : ChatSearchAction

    data class RecentlyFoundAdded(
        val chatId: Long,
    ) : ChatSearchAction

    data class RecentlyFoundRemoved(
        val chatId: Long,
    ) : ChatSearchAction

    data object RecentlyFoundCleared : ChatSearchAction

    data class TopChatsLoaded(
        val category: TopChatCategory,
        val chatIds: List<Long>,
    ) : ChatSearchAction

    data class TopChatRemoved(
        val category: TopChatCategory,
        val chatId: Long,
    ) : ChatSearchAction

    data class SimilarChatsLoaded(
        val chatId: Long,
        val similar: LoadedList<Long>,
    ) : ChatSearchAction

    data class SimilarBotsLoaded(
        val botUserId: Long,
        val similar: LoadedList<Long>,
    ) : ChatSearchAction

    data class RecommendedLoaded(
        val chatIds: List<Long>,
    ) : ChatSearchAction

    data class RecentInlineBotsLoaded(
        val userIds: List<Long>,
    ) : ChatSearchAction
}
