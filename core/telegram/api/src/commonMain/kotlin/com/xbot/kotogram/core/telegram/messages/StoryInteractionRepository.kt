package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import io.xbot.tdlib.api.ReactionType
import io.xbot.tdlib.api.StoryInteractions
import kotlinx.coroutines.flow.Flow

interface StoryInteractionRepository {
    fun storyInteractions(
        storyId: Int,
        query: String,
        onlyContacts: Boolean,
        preferForwards: Boolean,
        preferWithReaction: Boolean,
    ): Flow<StoryInteractions?>

    suspend fun loadMoreStoryInteractions(
        storyId: Int,
        query: String,
        onlyContacts: Boolean,
        preferForwards: Boolean,
        preferWithReaction: Boolean,
    ): Either<TelegramError, Boolean>

    fun chatStoryInteractions(
        storyPosterChatId: Long,
        storyId: Int,
        reactionType: ReactionType?,
        preferForwards: Boolean,
    ): Flow<StoryInteractions?>

    suspend fun loadMoreChatStoryInteractions(
        storyPosterChatId: Long,
        storyId: Int,
        reactionType: ReactionType?,
        preferForwards: Boolean,
    ): Either<TelegramError, Boolean>
}
