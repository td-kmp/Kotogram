package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.ReactionType

internal data class ChatStoryInteractionsKey(
    val storyPosterChatId: Long,
    val storyId: Int,
    val reactionType: ReactionType?,
    val preferForwards: Boolean,
)
