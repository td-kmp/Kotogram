package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.LoadedList
import io.xbot.tdlib.api.Chats
import io.xbot.tdlib.api.TopChatCategory
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

internal data class ChatSearchState(
    val recentlyFoundChatIds: List<Long> = [],
    val topChatIds: PersistentMap<TopChatCategory, List<Long>> = persistentMapOf(),
    val similarChats: PersistentMap<Long, LoadedList<Long>> = persistentMapOf(),
    val recommendedChatIds: List<Long> = [],
    val similarBots: PersistentMap<Long, LoadedList<Long>> = persistentMapOf(),
    val recentInlineBotIds: List<Long> = [],
    val groupsInCommon: PersistentMap<Long, ListSlot<Long, Chats>> = persistentMapOf(),
) : StoreState()
