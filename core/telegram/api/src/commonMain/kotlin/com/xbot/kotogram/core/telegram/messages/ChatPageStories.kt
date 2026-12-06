package com.xbot.kotogram.core.telegram.messages

import com.xbot.kotogram.core.telegram.PagedList
import io.xbot.tdlib.api.Story

data class ChatPageStories(
    val stories: PagedList<Story> = PagedList(),
    val pinnedStoryIds: List<Int> = [],
)
