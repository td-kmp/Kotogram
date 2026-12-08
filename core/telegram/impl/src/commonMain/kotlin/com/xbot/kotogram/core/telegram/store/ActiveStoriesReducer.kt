package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.ChatActiveStories
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateChatActiveStories
import kotlinx.collections.immutable.PersistentMap

internal fun AccountState.reduceActiveStories(update: Update): AccountState {
    val reduced = activeStories.reduce(update)
    return if (reduced === activeStories) this else copy(activeStories = reduced)
}

private fun PersistentMap<Long, ChatActiveStories>.reduce(update: Update): PersistentMap<Long, ChatActiveStories> =
    when (update) {
        is UpdateChatActiveStories -> update.let {
            val stories = it.activeStories
            if (stories.stories.isEmpty()) removing(stories.chatId) else putting(stories.chatId, stories)
        }

        else -> this
    }

// Workaround: TDLib may answer getChatActiveStories without an update; an empty answer stays out, as an update's does.
internal fun PersistentMap<Long, ChatActiveStories>.fillingActiveStories(
    stories: ChatActiveStories,
): PersistentMap<Long, ChatActiveStories> =
    if (stories.stories.isEmpty() || stories.chatId in this) this else putting(stories.chatId, stories)
