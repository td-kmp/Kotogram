package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.StoryInteraction
import io.xbot.tdlib.api.StoryInteractionTypeForward
import io.xbot.tdlib.api.StoryInteractionTypeRepost
import io.xbot.tdlib.api.StoryInteractionTypeView

// Adapted from TelegramCore's EngineStoryViewListContext.Item.uniqueId: a viewer once, each repost and forward apart.
internal val StoryInteraction.uniqueId: Any
    get() = when (val type = type) {
        is StoryInteractionTypeView -> actorId
        is StoryInteractionTypeForward -> type.message.chatId to type.message.id
        is StoryInteractionTypeRepost -> type.story.posterChatId to type.story.id
    }
