package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.messages.PendingUpload
import com.xbot.kotogram.core.telegram.messages.StoryStealthMode
import io.xbot.tdlib.api.Story
import io.xbot.tdlib.api.StoryFullId
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

internal data class StoriesState(
    val stories: PersistentMap<StoryFullId, Story> = persistentMapOf(),
    val uploads: PersistentMap<StoryFullId, PendingUpload> = persistentMapOf(),
    val stealthMode: StoryStealthMode = StoryStealthMode(),
) : StoreState()
