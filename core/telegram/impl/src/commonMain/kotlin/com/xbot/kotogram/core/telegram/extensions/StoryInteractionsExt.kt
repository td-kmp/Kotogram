package com.xbot.kotogram.core.telegram.extensions

import io.xbot.tdlib.api.BlockList
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.StoryInteraction
import io.xbot.tdlib.api.StoryInteractionTypeForward
import io.xbot.tdlib.api.StoryInteractionTypeRepost
import io.xbot.tdlib.api.StoryInteractionTypeView
import io.xbot.tdlib.api.StoryInteractions

internal fun StoryInteractions.appending(next: StoryInteractions): StoryInteractions {
    val known = interactions.mapTo(HashSet(), ::uniqueId)
    return next.copy(interactions = interactions + next.interactions.filter { uniqueId(it) !in known })
}

internal fun StoryInteractions.withBlockList(
    actorId: MessageSender,
    blockList: BlockList?,
): StoryInteractions {
    if (interactions.none { it.actorId == actorId && it.blockList != blockList }) return this
    return copy(
        interactions = interactions.map { if (it.actorId == actorId) it.copy(blockList = blockList) else it },
    )
}

// Adapted from TelegramCore's EngineStoryViewListContext.Item.uniqueId: a viewer once, each repost and forward apart.
private fun uniqueId(interaction: StoryInteraction): Any = when (val type = interaction.type) {
    is StoryInteractionTypeView -> interaction.actorId
    is StoryInteractionTypeForward -> type.message.chatId to type.message.id
    is StoryInteractionTypeRepost -> type.story.posterChatId to type.story.id
}
