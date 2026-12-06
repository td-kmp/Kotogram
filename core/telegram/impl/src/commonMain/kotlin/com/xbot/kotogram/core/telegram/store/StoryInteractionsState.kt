package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.StoryInteractions
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

internal class StoryInteractionsState(
    val own: PersistentMap<StoryInteractionsKey, StoryInteractions> = persistentMapOf(),
    val chats: PersistentMap<ChatStoryInteractionsKey, StoryInteractions> = persistentMapOf(),
) {
    fun copy(
        own: PersistentMap<StoryInteractionsKey, StoryInteractions> = this.own,
        chats: PersistentMap<ChatStoryInteractionsKey, StoryInteractions> = this.chats,
    ) = StoryInteractionsState(own, chats)
}
