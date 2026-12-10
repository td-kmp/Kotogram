package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.messages.PendingUpload
import com.xbot.kotogram.core.telegram.messages.StoryPostResult
import com.xbot.kotogram.core.telegram.messages.StoryStealthMode
import io.xbot.tdlib.api.Story
import io.xbot.tdlib.api.StoryFullId
import io.xbot.tdlib.api.StoryInteraction
import io.xbot.tdlib.api.StoryInteractions
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf

internal data class StoriesState(
    val stories: PersistentMap<StoryFullId, Story> = persistentMapOf(),
    val uploads: PersistentMap<StoryFullId, PendingUpload> = persistentMapOf(),
    val stealthMode: StoryStealthMode = StoryStealthMode(),
    val interactions: PersistentMap<StoryInteractionsKey, ListSlot<StoryInteraction, StoryInteractions>> =
        persistentMapOf(),
    val chatInteractions: PersistentMap<ChatStoryInteractionsKey, ListSlot<StoryInteraction, StoryInteractions>> =
        persistentMapOf(),
    val postResults: PersistentList<StoryPostResult> = persistentListOf(),
) : StoreState()
