package com.xbot.kotogram.core.telegram.store

import com.xbot.kotogram.core.telegram.messages.PendingUpload
import com.xbot.kotogram.core.telegram.messages.StoryStealthMode
import io.xbot.tdlib.api.Story
import io.xbot.tdlib.api.StoryFullId
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf

internal class StoriesState(
    val stories: PersistentMap<StoryFullId, Story> = persistentMapOf(),
    val uploads: PersistentMap<StoryFullId, PendingUpload> = persistentMapOf(),
    val stealthMode: StoryStealthMode = StoryStealthMode(),
) {
    fun copy(
        stories: PersistentMap<StoryFullId, Story> = this.stories,
        uploads: PersistentMap<StoryFullId, PendingUpload> = this.uploads,
        stealthMode: StoryStealthMode = this.stealthMode,
    ) = StoriesState(stories, uploads, stealthMode)
}
