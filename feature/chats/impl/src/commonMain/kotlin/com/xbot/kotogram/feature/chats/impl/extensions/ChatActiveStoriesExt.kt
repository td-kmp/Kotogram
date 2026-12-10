package com.xbot.kotogram.feature.chats.impl.extensions

import com.xbot.kotogram.feature.chats.impl.screen.list.StoriesModel
import io.xbot.tdlib.api.ChatActiveStories

internal fun ChatActiveStories.storiesModel(): StoriesModel? {
    if (stories.isEmpty()) return null
    val unseen = stories.filter { it.storyId > maxReadStoryId }
    return when {
        stories.any { it.isLive } -> StoriesModel.Live
        else -> StoriesModel.Stories(stories.size, unseen.size, unseen.any { it.isForCloseFriends })
    }
}
