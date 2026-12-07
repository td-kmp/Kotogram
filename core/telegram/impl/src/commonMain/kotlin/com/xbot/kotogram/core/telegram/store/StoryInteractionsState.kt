package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.StoryInteractions
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

internal data class StoryInteractionsState(
    val own: PersistentMap<StoryInteractionsKey, StoryInteractions> = persistentMapOf(),
    val chats: PersistentMap<ChatStoryInteractionsKey, StoryInteractions> = persistentMapOf(),
) : StoreState()
