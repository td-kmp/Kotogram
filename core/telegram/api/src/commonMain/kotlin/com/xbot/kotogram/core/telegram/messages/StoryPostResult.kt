package com.xbot.kotogram.core.telegram.messages

import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.CanPostStoryResult
import io.xbot.tdlib.api.Story

sealed interface StoryPostResult {
    data class Succeeded(
        val story: Story,
        val oldStoryId: Int,
    ) : StoryPostResult

    data class Failed(
        val story: Story,
        val error: TelegramError,
        val errorType: CanPostStoryResult?,
    ) : StoryPostResult
}
