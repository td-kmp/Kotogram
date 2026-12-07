package com.xbot.kotogram.core.telegram.messages

import com.xbot.kotogram.core.telegram.PagedContext
import io.xbot.tdlib.api.ReactionType
import io.xbot.tdlib.api.StoryInteraction
import io.xbot.tdlib.api.StoryInteractions

interface StoryInteractionRepository {
    fun storyInteractionsContext(
        storyId: Int,
        query: String,
        onlyContacts: Boolean,
        preferForwards: Boolean,
        preferWithReaction: Boolean,
    ): PagedContext<StoryInteraction, StoryInteractions>

    fun chatStoryInteractionsContext(
        storyPosterChatId: Long,
        storyId: Int,
        reactionType: ReactionType?,
        preferForwards: Boolean,
    ): PagedContext<StoryInteraction, StoryInteractions>
}
