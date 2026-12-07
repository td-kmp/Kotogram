package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.ChatActiveStories

internal data class ActiveStoriesLoaded(
    val stories: ChatActiveStories,
) : AccountAction
