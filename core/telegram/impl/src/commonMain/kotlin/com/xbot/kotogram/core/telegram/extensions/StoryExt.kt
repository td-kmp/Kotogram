package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.Story
import io.xbot.tdlib.api.StoryFullId

internal val Story.fullId: StoryFullId
    get() = StoryFullId(posterChatId = posterChatId, storyId = id)
