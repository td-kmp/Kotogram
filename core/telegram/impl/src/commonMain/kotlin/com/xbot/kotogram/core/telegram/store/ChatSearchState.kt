package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.PagedList
import io.xbot.tdlib.api.TopChatCategory
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

internal data class ChatSearchState(
    val recentlyFoundChatIds: List<Long> = [],
    val topChatIds: PersistentMap<TopChatCategory, List<Long>> = persistentMapOf(),
    val similarChats: PersistentMap<Long, PagedList<Long>> = persistentMapOf(),
    val recommendedChatIds: List<Long> = [],
    val similarBots: PersistentMap<Long, PagedList<Long>> = persistentMapOf(),
    val recentInlineBotIds: List<Long> = [],
) : StoreState()
