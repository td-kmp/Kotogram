package com.xbot.kotogram.core.telegram.extensions

import com.xbot.kotogram.core.telegram.LoadedList
import com.xbot.kotogram.core.telegram.store.ChatSearchState
import io.xbot.tdlib.api.TopChatCategory

internal fun ChatSearchState.withRecentlyFound(chatIds: List<Long>): ChatSearchState =
    copy(recentlyFoundChatIds = chatIds)

internal fun ChatSearchState.clearingRecentlyFound(): ChatSearchState = copy(recentlyFoundChatIds = [])

internal fun ChatSearchState.withTopChats(
    category: TopChatCategory,
    chatIds: List<Long>,
): ChatSearchState = copy(topChatIds = topChatIds.putting(category, chatIds))

internal fun ChatSearchState.removingTopChat(
    category: TopChatCategory,
    chatId: Long,
): ChatSearchState {
    val ids = topChatIds[category]
    return if (ids == null) this else copy(topChatIds = topChatIds.putting(category, ids - chatId))
}

internal fun ChatSearchState.withRecommendedChats(chatIds: List<Long>): ChatSearchState =
    copy(recommendedChatIds = chatIds)

internal fun ChatSearchState.withRecentInlineBots(userIds: List<Long>): ChatSearchState =
    copy(recentInlineBotIds = userIds)

internal fun ChatSearchState.addingRecentlyFound(chatId: Long): ChatSearchState = copy(
    recentlyFoundChatIds =
        [chatId] + (recentlyFoundChatIds - chatId),
)

internal fun ChatSearchState.removingRecentlyFound(chatId: Long): ChatSearchState = copy(
    recentlyFoundChatIds =
        recentlyFoundChatIds - chatId,
)

internal fun ChatSearchState.withSimilarChats(
    chatId: Long,
    similar: LoadedList<Long>,
): ChatSearchState = copy(similarChats = similarChats.putting(chatId, similar))

internal fun ChatSearchState.withSimilarBots(
    botUserId: Long,
    similar: LoadedList<Long>,
): ChatSearchState = copy(similarBots = similarBots.putting(botUserId, similar))
