package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.ChatActiveStories
import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateChatActiveStories
import kotlinx.collections.immutable.PersistentMap

internal object ActiveStoriesReducer : SliceReducer<PersistentMap<Long, ChatActiveStories>>(
    AccountState::activeStories,
    { state, stories -> state.copy(activeStories = stories) },
) {
    override fun reduce(
        slice: PersistentMap<Long, ChatActiveStories>,
        update: Update,
    ): PersistentMap<Long, ChatActiveStories> {
        if (update !is UpdateChatActiveStories) return slice
        val stories = update.activeStories
        return if (stories.stories.isEmpty()) slice.removing(stories.chatId) else slice.putting(stories.chatId, stories)
    }
}
