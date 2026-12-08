package com.xbot.kotogram.core.telegram.extensions

import com.xbot.kotogram.core.telegram.store.ListSlot
import com.xbot.kotogram.core.telegram.store.StoriesState
import io.xbot.tdlib.api.BlockList
import io.xbot.tdlib.api.MessageSender
import io.xbot.tdlib.api.StoryInteraction
import io.xbot.tdlib.api.StoryInteractions

// Adapted from TelegramCore's isBlockedFromStories on peers: a viewer shows the block list the sender has now.
internal fun StoriesState.blockingInteractions(
    sender: MessageSender,
    blockList: BlockList?,
): StoriesState {
    fun ListSlot<StoryInteraction, StoryInteractions>.blocking() = editingList {
        replacing({ it.uniqueId == sender }) { if (it.blockList == blockList) it else it.copy(blockList = blockList) }
    }
    val viewers = interactions.editing { _, slot -> slot.blocking() }
    val chatViewers = chatInteractions.editing { _, slot -> slot.blocking() }
    return if (viewers === interactions && chatViewers === chatInteractions) {
        this
    } else {
        copy(interactions = viewers, chatInteractions = chatViewers)
    }
}
