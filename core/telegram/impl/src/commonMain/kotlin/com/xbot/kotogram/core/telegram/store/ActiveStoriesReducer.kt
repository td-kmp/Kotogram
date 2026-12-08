package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.ChatActiveStories
import io.xbot.tdlib.api.UpdateChatActiveStories
import kotlinx.collections.immutable.PersistentMap

internal fun AccountState.reduceActiveStories(action: Any): AccountState {
    val reduced = activeStories.reduce(action)
    return if (reduced === activeStories) this else copy(activeStories = reduced)
}

private fun PersistentMap<Long, ChatActiveStories>.reduce(action: Any): PersistentMap<Long, ChatActiveStories> =
    when (action) {
        is UpdateChatActiveStories -> action.let {
            val stories = it.activeStories
            if (stories.stories.isEmpty()) removing(stories.chatId) else putting(stories.chatId, stories)
        }

        // Workaround: TDLib may answer getChatActiveStories without an update; an empty answer stays out, as an update's does.
        is ActiveStoriesLoaded -> action.let {
            val stories = it.stories
            if (stories.stories.isEmpty() || stories.chatId in this) this else putting(stories.chatId, stories)
        }

        else -> this
    }
